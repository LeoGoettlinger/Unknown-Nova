//! Index-declared resource/shader ZIP seeds. Inactive hash-addressed cache only.
//! No extraction, game activation, options editing or compatibility/sandbox promise.
use super::*;
use serde::{Deserialize,Serialize};
use std::path::PathBuf;
use tokio::io::AsyncWriteExt;
const MAX: u64=128*1024*1024;
const CACHE_MAX: u64=1024*1024*1024;
#[derive(Debug,Clone,PartialEq,Eq,Serialize,Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Seed {pub file:String,pub size:u64,pub sha256:String,pub sha512:String}
pub struct Transfer {pub file:String,url:reqwest::Url,size:u64,sha512:String}
pub fn validate_path(path:&str)->Result<()> {
    ensure!((path.starts_with("resourcepacks/") || path.starts_with("shaderpacks/")) && path.split('/').count()==2,"Nur ZIPs direkt in resourcepacks/ oder shaderpacks/ als Indexdaten");
    super::overrides::allowed(path)
}
fn hash(value:&str)->Result<()> {ensure!(value.len()==128 && value.bytes().all(|b|b.is_ascii_digit() || (b'a'..=b'f').contains(&b)),"Ungültiger Daten-SHA-512");Ok(())}
fn base(root:&Path)->PathBuf {root.join("pack-data-cache")}
fn target(root:&Path,sha512:&str)->Result<PathBuf> {hash(sha512)?;let path=base(root).join(sha512);crate::regular_path(&path)?;Ok(path)}
fn zip_header(bytes:&[u8])->Result<()> {ensure!(bytes.starts_with(b"PK\x03\x04") || bytes.starts_with(b"PK\x05\x06"),"Indexdaten haben keinen unterstützten ZIP-Header");Ok(())}
pub(crate) fn validate_seed(seed:&Seed)->Result<()> {validate_path(&seed.file)?;hash(&seed.sha512)?;crate::checksum(&seed.sha256)?;ensure!(seed.size>=4 && seed.size<=MAX,"Ungültige ZIP-Datengröße");Ok(())}
fn inspect(root:&Path,path:&str,sha512:&str,size:u64)->Result<Seed> {
    validate_path(path)?;hash(sha512)?;ensure!((4..=MAX).contains(&size),"Ungültige ZIP-Datengröße");
    let bytes=crate::local_files::read_regular_limited(&target(root,sha512)?,size)?;
    ensure!(bytes.len() as u64==size && base16ct::lower::encode_string(&Sha512::digest(&bytes))==sha512,"Gecachte ZIP-Daten verändert/unvollständig");zip_header(&bytes)?;
    Ok(Seed{file:path.into(),size,sha256:crate::sha256(&bytes),sha512:sha512.into()})
}
/// Data are mutable game-owned seeds after installation; validate cache only when copying.
pub(crate) fn bytes(root:&Path,seed:&Seed)->Result<Vec<u8>> {
    validate_seed(seed)?;let actual=inspect(root,&seed.file,&seed.sha512,seed.size)?;ensure!(actual==*seed,"Datenquelle seit Vorschau verändert");
    let bytes=crate::local_files::read_regular_limited(&target(root,&seed.sha512)?,seed.size)?;
    ensure!(bytes.len() as u64==seed.size && crate::sha256(&bytes)==seed.sha256,"Datenquelle während Kopieren verändert");Ok(bytes)
}
fn available(root:&Path,sha512:&str,size:u64)->Result<()> {
    let path=target(root,sha512)?;ensure!(!path.try_exists()?,"Datenziel vorhanden; niemals überschrieben");
    let dir=base(root);crate::regular_path(&dir)?;let mut count=0;let mut total=size;
    if dir.try_exists()? {for entry in fs::read_dir(&dir)? {
        let path=entry?.path();crate::regular_path(&path)?;let meta=fs::symlink_metadata(path)?;
        ensure!(meta.is_file(),"Daten-Cache enthält Spezialdatei/Verzeichnis");count+=1;ensure!(count<256,"Maximal 256 Cachedateien");
        total=total.checked_add(meta.len()).context("Cachegröße übergelaufen")?;ensure!(total<=CACHE_MAX,"Daten-Cache überschreitet 1 GiB; keine automatische Bereinigung");
    }}
    ensure!(total<=CACHE_MAX,"Daten-Cache überschreitet 1 GiB");Ok(())
}
pub(super) fn row(root:&Path,path:&str,sha512:&str,size:u64,downloads:&[String],required:bool)->Result<Row> {
    validate_path(path)?;hash(sha512)?;ensure!((4..=MAX).contains(&size),"ZIP-Indexdatei maximal 128 MiB, mindestens vier Bytes");
    let artifact=inspect(root,path,sha512,size).ok().map(|s|ModFile{file:s.file,size:s.size,sha256:s.sha256});
    let approved=downloads.iter().any(|s|super::download::approved_zip_url(s).is_ok());
    let downloadable=artifact.is_none() && approved && available(root,sha512,size).is_ok();
    let issue=artifact.is_none().then(||"ZIP fehlt oder ist verändert; Quelle separat wählen, keine Teilinstallation".into());
    Ok(Row{file:path.into(),required,artifact,issue,downloadable,download_size:size,download_origin:approved.then(||"https://cdn.modrinth.com".into())})
}
pub(crate) fn seed(root:&Path,index:&[u8],path:&str)->Result<Seed> {
    let index:Index=serde_json::from_slice(index)?;
    let entry=index.files.into_iter().find(|f|f.path==path).context("ZIP fehlt im Index")?;
    inspect(root,path,entry.hashes.get("sha512").context("SHA-512 fehlt")?,entry.file_size)
}
pub(super) fn transfers(index:&[u8],selected:&[String])->Result<Vec<Transfer>> {
    let index:Index=serde_json::from_slice(index)?;let mut result=vec![];let mut seen=std::collections::HashMap::new();
    for name in selected {
        validate_path(name)?;
        let entry=index.files.iter().find(|f|f.path==*name).context("ZIP fehlt im Index")?;
        let sha512=entry.hashes.get("sha512").context("SHA-512 fehlt")?;hash(sha512)?;
        ensure!((4..=MAX).contains(&entry.file_size),"Ungültige ZIP-Datengröße");
        if let Some(size)=seen.insert(sha512.clone(),entry.file_size) {ensure!(size==entry.file_size,"Widersprüchliche ZIP-Größen für denselben Hash");continue;}
        let url=entry.downloads.iter().find_map(|s|super::download::approved_zip_url(s).ok()).context("ZIP-Downloadquelle nicht freigegeben")?;
        result.push(Transfer{file:name.clone(),url,size:entry.file_size,sha512:sha512.clone()});
    }Ok(result)
}
pub async fn stage(root:&Path,client:&super::download::Client,transfer:&Transfer)->Result<Seed> {
    super::download::approved_zip_url(transfer.url.as_str())?;available(root,&transfer.sha512,transfer.size)?;
    let response=client.0.get(transfer.url.clone()).send().await.context("ZIP-CDN nicht erreichbar")?;
    receive(root,transfer,response).await
}
async fn receive(root:&Path,transfer:&Transfer,mut response:reqwest::Response)->Result<Seed> {
    ensure!(response.status()==reqwest::StatusCode::OK,"ZIP-Download HTTP {}; keine Weiterleitungen",response.status().as_u16());
    ensure!(response.content_length().is_none_or(|s|s==transfer.size),"ZIP-Downloadgröße abweichend");
    available(root,&transfer.sha512,transfer.size)?;let dir=base(root);fs::create_dir_all(&dir)?;
    let temporary=tempfile::Builder::new().prefix(".nova-data-").suffix(".part").tempfile_in(&dir)?;
    let mut out=tokio::fs::File::from_std(temporary.reopen()?);let mut digest=Sha512::new();let mut size=0u64;let mut header=vec![];
    while let Some(chunk)=response.chunk().await.context("ZIP-Download unterbrochen")? {
        size+=chunk.len() as u64;ensure!(size<=transfer.size,"ZIP-Download überschreitet Indexgröße");
        header.extend(chunk.iter().take(4-header.len()).copied());digest.update(&chunk);out.write_all(&chunk).await?;
    }
    ensure!(size==transfer.size && base16ct::lower::encode_string(&digest.finalize())==transfer.sha512,"ZIP unvollständig oder SHA-512 abweichend");zip_header(&header)?;
    out.flush().await?;out.sync_all().await?;drop(out);
    // Quota was checked before staging; caller retains the root lease.
    // Publish no-clobber; an interrupted transfer drops only its own temporary file.
    let target=target(root,&transfer.sha512)?;ensure!(!target.try_exists()?,"Datenziel bereits vorhanden");
    temporary.persist_noclobber(target).map_err(|e|e.error)?;
    inspect(root,&transfer.file,&transfer.sha512,transfer.size)
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::io::{Read,Write};
    fn root()->tempfile::TempDir {tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap()}
    fn zip()->Vec<u8> {let mut z=b"PK\x05\x06".to_vec();z.resize(22,0);z}
    fn transfer(bytes:&[u8])->Transfer {Transfer{file:"resourcepacks/Pack.zip".into(),url:super::super::download::approved_zip_url("https://cdn.modrinth.com/data/P/versions/V/Pack.zip").unwrap(),size:bytes.len() as u64,sha512:base16ct::lower::encode_string(&Sha512::digest(bytes))}}
    async fn response(status:u16,body:&[u8],length:usize)->reqwest::Response {
        let listener=std::net::TcpListener::bind("127.0.0.1:0").unwrap();let address=listener.local_addr().unwrap();let body=body.to_vec();
        std::thread::spawn(move || {let (mut stream,_)=listener.accept().unwrap();let mut input=[0u8;4096];let _=stream.read(&mut input);write!(stream,"HTTP/1.1 {status} Fixture\r\nContent-Length: {length}\r\nConnection: close\r\n\r\n").unwrap();let _=stream.write_all(&body);});
        reqwest::Client::builder().no_proxy().redirect(reqwest::redirect::Policy::none()).build().unwrap().get(format!("http://{address}/test")).send().await.unwrap()
    }
    #[test] fn paths_and_cdns_do_not_extend_jar_download_permissions() {
        for path in ["resourcepacks/Pack.zip","shaderpacks/Shader+1.zip"] {validate_path(path).unwrap();}
        for path in ["config/a.json","saves/x.zip","resourcepacks/../x.zip","resourcepacks/a/b.zip","resourcepacks/CON.zip","Resourcepacks/a.zip","shaderpacks/a.jar","shaderpacks/.x.zip","resourcepacks/a.zip.exe"] {assert!(validate_path(path).is_err(),"{path}");}
        let url="https://cdn.modrinth.com/data/P/versions/V/Pack%2B1.zip";
        assert!(super::super::download::approved_zip_url(url).is_ok());assert!(super::super::download::approved_url(url).is_err());
        for url in ["http://cdn.modrinth.com/data/P/versions/V/P.zip","https://cdn.modrinth.com.evil.test/data/P/versions/V/P.zip","https://cdn.modrinth.com/data/P/versions/V/%2e%2e%2fP.zip","https://cdn.modrinth.com/data/P/versions/V/P.zip?token=x","https://user:pass@cdn.modrinth.com/data/P/versions/V/P.zip","https://cdn.modrinth.com/data/P/versions/V/P.jar"] {assert!(super::super::download::approved_zip_url(url).is_err(),"{url}");}
    }
    #[tokio::test] async fn receive_publishes_only_verified_inactive_cache_and_never_overwrites() {
        let r=root();let bytes=zip();let t=transfer(&bytes);let seed=receive(r.path(),&t,response(200,&bytes,bytes.len()).await).await.unwrap();
        assert_eq!(self::bytes(r.path(),&seed).unwrap(),bytes);assert!(!r.path().join("pack-instances").exists());assert!(!r.path().join("instances").exists());assert!(!r.path().join("active-modpack.json").exists());
        assert!(receive(r.path(),&t,response(200,&bytes,bytes.len()).await).await.is_err());assert_eq!(fs::read(target(r.path(),&t.sha512).unwrap()).unwrap(),bytes);
        assert_eq!(fs::read_dir(base(r.path())).unwrap().count(),1);
    }
    #[tokio::test] async fn status_length_hash_truncation_and_header_errors_leave_no_published_or_partial_file() {
        for case in 0..6 {
            let r=root();let bytes=zip();let mut t=transfer(&bytes);
            let (status,body,length)=match case {0=>(302,bytes.clone(),bytes.len()),1=>(407,bytes.clone(),bytes.len()),2=>(200,bytes.clone(),bytes.len()+1),3=>{t.sha512="a".repeat(128);(200,bytes.clone(),bytes.len())},4=>(200,bytes[..4].to_vec(),bytes.len()),_=>{let bad=vec![b'x';22];t=transfer(&bad);(200,bad.clone(),bad.len())}};
            assert!(receive(r.path(),&t,response(status,&body,length).await).await.is_err(),"case {case}");
            assert!(!base(r.path()).exists() || fs::read_dir(base(r.path())).unwrap().next().is_none(),"case {case}");
        }
    }
    #[tokio::test] async fn cancelled_body_cleans_its_partial_file() {
        let r=root();let t=transfer(&zip());let listener=std::net::TcpListener::bind("127.0.0.1:0").unwrap();let address=listener.local_addr().unwrap();
        let (release,hold)=std::sync::mpsc::channel::<()>();
        std::thread::spawn(move || {let (mut stream,_)=listener.accept().unwrap();let mut input=[0u8;4096];let _=stream.read(&mut input);stream.write_all(b"HTTP/1.1 200 OK\r\nContent-Length: 22\r\n\r\nPK\x05\x06").unwrap();let _=hold.recv_timeout(std::time::Duration::from_secs(5));});
        let res=reqwest::Client::builder().no_proxy().build().unwrap().get(format!("http://{address}/test")).send().await.unwrap();
        assert!(tokio::time::timeout(std::time::Duration::from_millis(100),receive(r.path(),&t,res)).await.is_err());drop(release);
        assert!(fs::read_dir(base(r.path())).unwrap().next().is_none());
    }
    #[test] fn cache_quota_and_existing_corruption_never_trigger_a_repair() {
        let r=root();let bytes=zip();let t=transfer(&bytes);fs::create_dir(base(r.path())).unwrap();let path=target(r.path(),&t.sha512).unwrap();fs::write(&path,b"damaged").unwrap();
        let row=row(r.path(),&t.file,&t.sha512,t.size,&[t.url.to_string()],true).unwrap();assert!(row.artifact.is_none() && !row.downloadable);assert_eq!(fs::read(path).unwrap(),b"damaged");
        let huge=base(r.path()).join("large");let file=fs::File::create(huge).unwrap();file.set_len(CACHE_MAX).unwrap();assert!(available(r.path(),&"b".repeat(128),22).is_err());
    }
    #[cfg(unix)] #[test] fn symlink_or_fifo_cache_is_never_opened_as_data() {
        let r=root();let t=transfer(&zip());fs::create_dir(base(r.path())).unwrap();let path=target(r.path(),&t.sha512).unwrap();
        std::os::unix::fs::symlink(r.path().join("missing"),&path).unwrap();assert!(inspect(r.path(),&t.file,&t.sha512,t.size).is_err());fs::remove_file(&path).unwrap();
        assert!(std::process::Command::new("mkfifo").arg(&path).status().unwrap().success());let (send,recv)=std::sync::mpsc::channel();
        std::thread::spawn(move || {let _=send.send(inspect(r.path(),&t.file,&t.sha512,t.size).is_err());});assert!(recv.recv_timeout(std::time::Duration::from_secs(2)).unwrap());
    }
}
