//! Debug-only probe of the production installer with a freshly built real client bundle.
//! No Tauri IPC/JVM/game/account/signing acceptance is claimed by this executable.
use anyhow::{ensure,Context,Result};
use std::{fs,path::PathBuf,process::Command};
use unknown_nova_core as core;

#[cfg(debug_assertions)]
#[tokio::main]
async fn main()->Result<()>{
    ensure!(cfg!(debug_assertions),"CI probe must not run as a release executable");
    let args:Vec<_>=std::env::args().collect();
    if args.get(1).map(String::as_str)==Some("--verify"){
        let root=PathBuf::from(args.get(2).context("Missing root")?);let _lock=core::acquire(&root)?;
        let installed=core::read_installed(&root)?.context("Missing installed pointer after actual process restart")?;
        core::verify(&root,&installed)?;println!("PASS offline verify after actual probe process restart");return Ok(());
    }
    ensure!(args.len()==3,"Use distribution_smoke BUNDLE NEW-DATA-DIRECTORY");
    let bundle=PathBuf::from(&args[1]).canonicalize()?;let base=PathBuf::from(&args[2]);
    ensure!(!base.try_exists()?,"Only a new disposable data directory is allowed");fs::create_dir_all(&base)?;
    let manifest:core::Manifest=serde_json::from_slice(&fs::read(bundle.join(core::MANIFEST_NAME))?)?;let target=manifest.target()?;
    let root=target.workspace(&base);
    let sentinel=base.join("instances/default/saves/foreign-world/sentinel.txt");fs::create_dir_all(sentinel.parent().unwrap())?;fs::write(&sentinel,b"retain-user-data")?;
    let lock=core::acquire(&root)?;
    let first=core::install_ci_bundle(&root,&bundle).await?;core::verify(&root,&first)?;
    core::targets::validate_profiles(&first.manifest,&serde_json::from_slice(&fs::read(bundle.join("fabric-profile.json"))?)?,&serde_json::from_slice(&fs::read(bundle.join("minecraft-profile.json"))?)?)?;
    drop(lock);
    ensure!(Command::new(std::env::current_exe()?).arg("--verify").arg(&root).status()?.success(),"Offline restart verifier failed");
    let _lock=core::acquire(&root)?;
    let update=base.join("bundle-update");fs::create_dir(&update)?;
    let mut next=manifest.clone();next.sequence+=1;next.version.push_str(".update");
    for file in &mut next.files{
        fs::copy(bundle.join(&file.name),update.join(&file.name))?;
        file.url=format!("https://github.com/{}/releases/download/client-v{}/{}",core::REPOSITORY,next.version,file.name);
    }
    fs::write(update.join(core::MANIFEST_NAME),serde_json::to_vec(&next)?)?;
    let second=core::install_ci_bundle(&root,&update).await?;core::verify(&root,&second)?;
    let pointer=fs::read(root.join("installed.json"))?;
    ensure!(core::install_ci_bundle(&root,&bundle).await.is_err(),"Automatic downgrade accepted");
    ensure!(fs::read(root.join("installed.json"))?==pointer,"Rejected downgrade changed pointer");
    let release=core::release_dir(&root,&second)?;fs::write(release.join("unknown-nova.jar"),b"simulated managed corruption")?;
    ensure!(core::verify(&root,&second).is_err(),"Managed corruption not rejected");
    core::install_ci_bundle(&root,&update).await?;core::verify(&root,&second)?;
    ensure!(fs::read(&sentinel)?==b"retain-user-data","Foreign world changed");
    let evidence=serde_json::json!({"minecraft":target.minecraft(),"fabric_loader":target.loader(),"real_built_client_sha256":manifest.files.iter().find(|f|f.name=="unknown-nova.jar").unwrap().sha256,"install":true,"actual_probe_process_restart_offline_verify":true,"update":true,"downgrade_rejected":true,"corruption_rejected":true,"repair":true,"foreign_world_retained":true,"scope":"production core installer + semantic profile preparation using real client bundle; NOT native UI, actual JVM/game launch, accounts, hardware, publication or release acceptance"});
    fs::write(base.join("distribution-evidence.json"),serde_json::to_vec_pretty(&evidence)?)?;
    println!("PASS real built {} distribution install/update/repair + offline probe restart; NOT actual launcher-to-game acceptance",target.minecraft());Ok(())
}

#[cfg(not(debug_assertions))]
fn main(){eprintln!("Distribution smoke is debug-only, not a release executable");std::process::exit(1);}
