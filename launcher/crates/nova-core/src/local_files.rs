//! Bounded reads of existing regular launcher data. No creation or fallback.
//! Rejects existing symlink components and special files before opening; checks the
//! opened handle again. Not an adversarial filesystem/TOCTOU sandbox: an external
//! process replacing a regular file with a FIFO between check and open is not covered.
use anyhow::{ensure, Context, Result};
use std::{fs, io::Read, path::Path};

fn limited(reader: impl Read, max: u64) -> Result<Vec<u8>> {
    let probe = max.checked_add(1).context("Ungültige Dateigrößengrenze")?;
    let mut bytes = Vec::new();
    reader.take(probe).read_to_end(&mut bytes)?;
    ensure!(bytes.len() as u64 <= max, "Lokale Datei überschreitet die erlaubte Größe");
    Ok(bytes)
}
/// Inclusive byte limit, enforced on metadata AND on actual input (including growth).
/// Caller decides whether a missing file is allowed; missing/corrupt is never conflated.
pub fn read_regular_limited(path: &Path, max: u64) -> Result<Vec<u8>> {
    crate::regular_path(path)?;
    let before = fs::symlink_metadata(path)?;
    ensure!(before.is_file(), "Lokale Datei ist keine reguläre Datei");
    ensure!(before.len() <= max, "Lokale Datei überschreitet die erlaubte Größe");
    let file = fs::File::open(path)?;
    let opened = file.metadata()?;
    ensure!(opened.is_file(), "Geöffnete lokale Datei ist keine reguläre Datei");
    ensure!(opened.len() <= max, "Lokale Datei überschreitet die erlaubte Größe");
    limited(file, max)
}

#[cfg(test)]
mod tests {
    use super::*;
    fn root() -> tempfile::TempDir {tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap()}
    #[test]
    fn exact_boundary_empty_missing_and_directory_reads_never_create_or_change_data() {
        let root = root(); let path = root.path().join("data.json");
        assert!(read_regular_limited(&path, 4).is_err());assert!(!path.exists());
        assert!(read_regular_limited(root.path(), 4096).is_err());
        for bytes in [b"".as_slice(), b"1234", b"12345"] {
            fs::write(&path, bytes).unwrap();
            let result = read_regular_limited(&path, 4);
            if bytes.len()<=4 {assert_eq!(result.unwrap(), bytes);} else {assert!(result.is_err());}
            assert_eq!(fs::read(&path).unwrap(), bytes);
        }
        fs::write(&path, b"").unwrap();assert_eq!(read_regular_limited(&path,0).unwrap(),b"");
        fs::write(&path,b"x").unwrap();assert!(read_regular_limited(&path,0).is_err());
    }
    #[test]
    fn actual_input_is_bounded_even_without_trustworthy_length_metadata() {
        // Infinite reader models a file growing after metadata: at most max+1 bytes read.
        struct Counted<'a>(&'a std::cell::Cell<usize>);
        impl Read for Counted<'_> {
            fn read(&mut self, out:&mut [u8])->std::io::Result<usize> {out.fill(b'x');self.0.set(self.0.get()+out.len());Ok(out.len())}
        }
        for max in [0,1,4096,16383,1024*1024] {
            let count=std::cell::Cell::new(0);assert!(limited(Counted(&count),max).is_err());assert_eq!(count.get() as u64,max+1);
        }
        assert!(limited(b"".as_slice(),u64::MAX).is_err());
        assert_eq!(limited(b"1234".as_slice(),4).unwrap(),b"1234");
    }
    #[test]
    fn input_errors_are_not_returned_as_partial_valid_content() {
        struct Broken(bool);
        impl Read for Broken {
            fn read(&mut self, out:&mut [u8])->std::io::Result<usize> {
                if self.0 {return Err(std::io::Error::other("simulated read failure"));}
                self.0=true;out[0]=b'{';Ok(1)
            }
        }
        assert!(limited(Broken(false),4096).unwrap_err().to_string().contains("simulated read failure"));
    }
    #[cfg(unix)]
    #[test]
    fn existing_fifo_socket_symlink_and_symlinked_parent_fail_without_blocking() {
        use std::{os::unix::{fs::symlink,net::UnixListener},sync::mpsc,time::Duration};
        let root=root();let path=root.path().join("pipe");
        assert!(std::process::Command::new("mkfifo").arg(&path).status().unwrap().success());
        let socket=root.path().join("socket");let _listener=UnixListener::bind(&socket).unwrap();
        let data=root.path().join("regular");fs::write(&data,b"keep").unwrap();
        let link=root.path().join("link");symlink(&data,&link).unwrap();
        let dangling=root.path().join("dangling");symlink(root.path().join("missing"),&dangling).unwrap();
        let alias=root.path().join("alias");symlink(root.path(),&alias).unwrap();
        let paths=vec![path,socket,link,dangling,alias.join("regular")];
        let (send,receive)=mpsc::channel();
        std::thread::spawn(move || {let _=send.send(paths.iter().all(|p|read_regular_limited(p,4096).is_err()));});
        assert!(receive.recv_timeout(Duration::from_secs(2)).expect("Special files must be rejected before open"));
        assert_eq!(fs::read(data).unwrap(),b"keep");
    }
}
