/*
 * This file is part of LiquidLauncher (https://github.com/CCBlueX/LiquidLauncher)
 *
 * Copyright (c) 2015 - 2024 CCBlueX
 *
 * LiquidLauncher is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * LiquidLauncher is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with LiquidLauncher. If not, see <https://www.gnu.org/licenses/>.
 */

use anyhow::{ensure, Context, Result};
use async_compression::tokio::bufread::GzipDecoder;
use async_zip::base::read1::seek::ZipArchiveReader;
use std::path::{Path, PathBuf};
use tokio::fs::{create_dir_all, OpenOptions};
use tokio::io;
use tokio::io::{AsyncRead, AsyncReadExt, AsyncSeek, BufReader};
use tokio_util::compat::{FuturesAsyncReadCompatExt, TokioAsyncReadCompatExt};

/// Extracts everything from the ZIP archive to the output directory
///
/// Taken from https://github.com/Majored/rs-async-zip/blob/main/examples/file_extraction.rs
pub async fn zip_extract<R>(archive: R, out_dir: &Path) -> Result<()>
where
    R: AsyncRead + AsyncSeek + Unpin,
{
    let mut reader = ZipArchiveReader::open(BufReader::new(archive).compat()).await?;
    for index in 0..reader.cdrs().len() {
        let file_name = reader.cdrs()[index]
            .insecure_file_name
            .as_str()
            .context("A ZIP entry name is not UTF-8")?
            .to_owned();

        let path = out_dir.join(sanitize_file_path(&file_name));
        // If the filename of the entry ends with '/', it is treated as a directory.
        // This is implemented by previous versions of this crate and the Python Standard Library.
        // https://docs.rs/async_zip/0.0.8/src/async_zip/read/mod.rs.html#63-65
        // https://github.com/python/cpython/blob/820ef62833bd2d84a141adedd9a05998595d6b6d/Lib/zipfile.py#L528
        let entry_is_dir = file_name.ends_with('/');

        let mut entry_reader = reader.file(index).await?.compat();

        if entry_is_dir {
            // The directory may have been created if iteration is out of order.
            if !path.exists() {
                create_dir_all(&path).await?;
            }
        } else {
            // Creates parent directories. They may not exist if iteration is out of order
            // or the archive does not contain directory entries.
            let parent = path.parent().unwrap();
            if !parent.is_dir() {
                create_dir_all(parent).await?;
            }

            let mut writer = OpenOptions::new()
                .write(true)
                .create(true)
                .open(&path)
                .await
                .context("Failed to create extracted file")?;
            io::copy(&mut entry_reader, &mut writer).await?;
        }
    }
    Ok(())
}

/// The contents of the first ZIP entry whose name `matches`, if there is one.
pub async fn zip_entry<R>(archive: R, matches: impl Fn(&str) -> bool) -> Result<Option<Vec<u8>>>
where
    R: AsyncRead + AsyncSeek + Unpin,
{
    let mut reader = ZipArchiveReader::open(BufReader::new(archive).compat()).await?;
    let Some(index) = reader
        .cdrs()
        .iter()
        .position(|cdr| cdr.insecure_file_name.as_str().is_some_and(&matches))
    else {
        return Ok(None);
    };
    let mut contents = Vec::new();
    reader.file(index).await?.compat().read_to_end(&mut contents).await?;
    Ok(Some(contents))
}

/// Bounded, unique metadata read for user-supplied mods. Never extracts any entry.
pub async fn zip_entry_limited<R>(archive: R, name: &str, limit: usize) -> Result<Vec<u8>>
where R: AsyncRead + AsyncSeek + Unpin {
    let mut reader = ZipArchiveReader::open(BufReader::new(archive).compat()).await?;
    let indices: Vec<_> = reader.cdrs().iter().enumerate()
        .filter(|(_, cdr)| cdr.insecure_file_name.as_str() == Some(name))
        .map(|(index, _)| index).collect();
    ensure!(indices.len() == 1, "Missing/duplicate ZIP metadata entry: {name}");
    let mut contents = Vec::new();
    reader.file(indices[0]).await?.compat().take(limit as u64 + 1).read_to_end(&mut contents).await?;
    ensure!(contents.len() <= limit, "ZIP metadata exceeds size limit");
    Ok(contents)
}

/// Read one unique index plus bounded entry names for offline .mrpack inspection.
/// Never sanitizes paths into destinations and never extracts files.
pub async fn zip_index_with_names<R>(archive: R, name: &str, limit: usize) -> Result<(Vec<u8>, Vec<String>)>
where R: AsyncRead + AsyncSeek + Unpin {
    let mut reader = ZipArchiveReader::open(BufReader::new(archive).compat()).await?;
    ensure!(reader.cdrs().len() <= 4096, "Too many ZIP entries");
    let mut names = Vec::new(); let mut total = 0; let mut indices = Vec::new();
    for (index, cdr) in reader.cdrs().iter().enumerate() {
        let entry = cdr.insecure_file_name.as_str().context("Non-UTF-8 ZIP entry name")?;
        ensure!(entry.len() <= 1024, "ZIP entry name too long");
        total += entry.len(); ensure!(total <= 256 * 1024, "ZIP entry names exceed limit");
        if entry == name { indices.push(index); }
        names.push(entry.to_owned());
    }
    ensure!(indices.len() == 1, "Missing/duplicate ZIP metadata entry: {name}");
    let mut contents = Vec::new();
    reader.file(indices[0]).await?.compat().take(limit as u64 + 1).read_to_end(&mut contents).await?;
    ensure!(contents.len() <= limit, "ZIP metadata exceeds size limit");
    Ok((contents, names))
}

/// Write only one index entry, never any downloaded mod or overrides.
pub async fn write_modrinth_index(file: tokio::fs::File, bytes: &[u8]) -> Result<()> {
    ensure!(bytes.len() <= 512 * 1024, "Modrinth index too large");
    let mut writer = async_zip::base::write::ZipFileWriter::with_tokio(file);
    writer.write_entry_whole(async_zip::ZipEntryBuilder::new("modrinth.index.json".to_owned().into(), async_zip::Compression::Deflate), bytes).await?;
    writer.close().await?; Ok(())
}

pub async fn tar_gz_extract<R>(archive: R, out_dir: &Path) -> Result<()>
where
    R: AsyncRead + AsyncSeek + Unpin,
{
    let decoder = GzipDecoder::new(BufReader::new(archive));
    let mut ar = tokio_tar::Archive::new(decoder);
    ar.unpack(out_dir).await?;
    Ok(())
}

/// Returns a relative path without reserved names, redundant separators, ".", or "..".
fn sanitize_file_path(path: &str) -> PathBuf {
    // Replaces backwards slashes
    path.replace('\\', "/")
        // Sanitizes each component
        .split('/')
        .map(sanitize_filename::sanitize)
        .collect()
}

#[cfg(test)]
mod metadata_tests {
    use super::*;
    async fn archive(entries: &[(&str, &[u8])]) -> tempfile::NamedTempFile {
        let file = tempfile::NamedTempFile::new().unwrap();
        let mut writer = async_zip::base::write::ZipFileWriter::with_tokio(tokio::fs::File::create(file.path()).await.unwrap());
        for (name, bytes) in entries {
            writer.write_entry_whole(async_zip::ZipEntryBuilder::new((*name).to_owned().into(), async_zip::Compression::Deflate), bytes).await.unwrap();
        }
        writer.close().await.unwrap(); file
    }
    #[tokio::test]
    async fn metadata_reader_is_bounded_unique_and_never_extracts_paths() {
        let jar = archive(&[("fabric.mod.json", b"{}"), ("../../foreign", b"do not extract")]).await;
        assert_eq!(zip_entry_limited(tokio::fs::File::open(jar.path()).await.unwrap(), "fabric.mod.json", 16).await.unwrap(), b"{}");
        assert!(zip_entry_limited(tokio::fs::File::open(jar.path()).await.unwrap(), "missing", 16).await.is_err());
        assert!(zip_entry_limited(tokio::fs::File::open(jar.path()).await.unwrap(), "fabric.mod.json", 1).await.is_err());
        let duplicate = archive(&[("fabric.mod.json", b"{}"), ("fabric.mod.json", b"{}")]).await;
        assert!(zip_entry_limited(tokio::fs::File::open(duplicate.path()).await.unwrap(), "fabric.mod.json", 16).await.is_err());
    }
    #[tokio::test]
    async fn generated_modrinth_draft_roundtrips_as_one_bounded_entry() {
        let file = tempfile::NamedTempFile::new().unwrap();
        write_modrinth_index(tokio::fs::File::from_std(file.reopen().unwrap()), b"{}safety-test").await.unwrap();
        let (bytes, names) = zip_index_with_names(tokio::fs::File::open(file.path()).await.unwrap(), "modrinth.index.json", 512 * 1024).await.unwrap();
        assert_eq!(bytes, b"{}safety-test"); assert_eq!(names, ["modrinth.index.json"]);
        assert!(write_modrinth_index(tokio::fs::File::from_std(file.reopen().unwrap()), &vec![0; 512 * 1024 + 1]).await.is_err());
    }
    #[tokio::test]
    async fn pack_index_read_returns_names_without_extracting_and_enforces_bounds() {
        let jar = archive(&[("modrinth.index.json", b"{}"), ("../../escape", b"ignored")]).await;
        let (index, names) = zip_index_with_names(tokio::fs::File::open(jar.path()).await.unwrap(), "modrinth.index.json", 16).await.unwrap();
        assert_eq!(index, b"{}"); assert_eq!(names, ["modrinth.index.json", "../../escape"]);
        assert!(zip_index_with_names(tokio::fs::File::open(jar.path()).await.unwrap(), "modrinth.index.json", 1).await.is_err());
        let duplicate = archive(&[("modrinth.index.json", b"{}"), ("modrinth.index.json", b"{}")]).await;
        assert!(zip_index_with_names(tokio::fs::File::open(duplicate.path()).await.unwrap(), "modrinth.index.json", 16).await.is_err());
        let long_name = "a".repeat(1025);
        let long = archive(&[("modrinth.index.json", b"{}"), (&long_name, b"x")]).await;
        assert!(zip_index_with_names(tokio::fs::File::open(long.path()).await.unwrap(), "modrinth.index.json", 16).await.is_err());
    }

}
