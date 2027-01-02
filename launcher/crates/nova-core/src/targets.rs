//! Exact supported distribution targets. Workspaces are chosen once at process startup.
use anyhow::{bail, ensure, Result};
use std::path::{Path, PathBuf};

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Target { Mc26_2, Mc26_3 }
impl Target {
    pub fn parse(value:&str)->Result<Self>{match value {"26.2"=>Ok(Self::Mc26_2),"26.3"=>Ok(Self::Mc26_3),_=>bail!("Unbekanntes Minecraft-Ziel; nur 26.2 oder 26.3 erlaubt")}}
    pub fn minecraft(self)->&'static str {match self{Self::Mc26_2=>"26.2",Self::Mc26_3=>"26.3"}}
    pub fn loader(self)->&'static str {match self{Self::Mc26_2=>"0.19.3",Self::Mc26_3=>"0.20.1"}}
    pub fn workspace(self,base:&Path)->PathBuf {match self{Self::Mc26_2=>base.into(),Self::Mc26_3=>base.join("targets/26.3")}}
    pub fn from_arguments(args:impl IntoIterator<Item=String>)->Result<Self>{
        let mut selected=None;
        for arg in args {
            ensure!(arg!="--minecraft-target","Ziel als --minecraft-target=26.3 angeben");
            if let Some(value)=arg.strip_prefix("--minecraft-target="){
                ensure!(selected.is_none(),"Minecraft-Ziel mehrfach angegeben");selected=Some(Self::parse(value)?);
            }
        }
        Ok(selected.unwrap_or(Self::Mc26_2))
    }
}
#[cfg(test)] mod tests {
    use super::*;
    #[test] fn exact_versions_and_immutable_argument_selection(){
        assert_eq!(Target::from_arguments(Vec::new()).unwrap(),Target::Mc26_2);
        for target in [Target::Mc26_2,Target::Mc26_3]{
            assert_eq!(Target::from_arguments(vec!["--offline".into(),format!("--minecraft-target={}",target.minecraft())]).unwrap(),target);
            assert_eq!(Target::parse(target.minecraft()).unwrap(),target);
        }
        for args in [vec!["--minecraft-target"],vec!["--minecraft-target="],vec!["--minecraft-target=../26.3"],vec!["--minecraft-target=26.3 "] ,vec!["--minecraft-target=26.3","--minecraft-target=26.2"],vec!["--minecraft-target=26.3","--minecraft-target=26.3"]]{assert!(Target::from_arguments(args.into_iter().map(String::from)).is_err());}
    }
    #[test] fn two_target_workspaces_do_not_share_installed_pointers_worlds_or_mods(){
        let root=tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();let old=Target::Mc26_2.workspace(root.path());let new=Target::Mc26_3.workspace(root.path());
        assert_eq!(old,root.path());assert_ne!(old,new);
        for name in ["installed.json","settings.json","instances/default/saves/keep","custom-mods/26.2/keep"]{
            let file=old.join(name);std::fs::create_dir_all(file.parent().unwrap()).unwrap();std::fs::write(&file,b"26.2 unchanged").unwrap();
            assert!(!new.join(name).exists());
        }
        assert_eq!(Target::Mc26_2.loader(),"0.19.3");assert_eq!(Target::Mc26_3.loader(),"0.20.1");
    }
}

/// 26.3 currently starts only its managed client/API in a separate standard game.
/// Never adopt a 26.2 pack or silently ignore an existing selection/manual mod.
pub fn standalone_game(root:&Path)->Result<PathBuf>{
    for name in ["active-modpack.json","selected-pack-instance.json"]{
        let path=root.join(name);crate::regular_path(&path)?;
        ensure!(!path.try_exists()?,"26.3: vorhandene Packauswahl wird nicht still ignoriert; Modpack-Port noch offen");
    }
    let game=root.join("instances/default");crate::regular_path(&game)?;
    for dir in [root.join("custom-mods"),root.join("pack-instances"),game.join("mods")]{
        crate::regular_path(&dir)?;
        if dir.try_exists()? {ensure!(std::fs::metadata(&dir)?.is_dir() && std::fs::read_dir(&dir)?.next().is_none(),"26.3: nicht leere Zusatzmod-/Packverzeichnisse nicht automatisch übernehmen");}
    }
    Ok(game)
}
/// Validate semantic launch identities after the caller has verified all managed hashes.
pub fn validate_profiles(manifest:&crate::Manifest,fabric:&serde_json::Value,parent:&serde_json::Value)->Result<()> {
    let target=manifest.target()?;
    ensure!(fabric["id"]==format!("fabric-loader-{}-{}",target.loader(),target.minecraft()) && fabric["inheritsFrom"]==target.minecraft() && fabric["mainClass"]=="net.fabricmc.loader.impl.launch.knot.KnotClient","Fabric-Startprofil gehört nicht exakt zum gewählten Ziel");
    let libraries=fabric["libraries"].as_array().ok_or_else(||anyhow::anyhow!("Fabric-Bibliotheken fehlen"))?;
    let loaders:Vec<_>=libraries.iter().filter_map(|l|l["name"].as_str()).filter(|n|n.starts_with("net.fabricmc:fabric-loader:")).collect();
    ensure!(loaders==vec![format!("net.fabricmc:fabric-loader:{}",target.loader())],"Fabric-Loader-Bibliothek stimmt nicht mit dem Ziel überein");
    ensure!(parent["id"]==target.minecraft() && parent["mainClass"]=="net.minecraft.client.main.Main" && parent["javaVersion"]["majorVersion"]==25,"Minecraft-Startprofil/Java-Major gehört nicht zum gewählten Ziel");
    Ok(())
}

#[cfg(test)] mod launch_tests {
    use super::*;
    use serde_json::json;
    fn manifest(target:Target)->crate::Manifest{
        crate::Manifest{schema:2,version:"0.2.0-test".into(),sequence:1,minecraft:target.minecraft().into(),fabric_loader:target.loader().into(),java_major:25,
            files:crate::NAMES.iter().map(|n|crate::Artifact{name:(*n).into(),size:1,sha256:crate::sha256(b"a"),url:format!("https://github.com/{}/releases/download/client-v0.2.0-test/{n}",crate::REPOSITORY)}).collect(),
            java_packages:vec![crate::JavaPackage{vendor:"temurin".into(),os:"linux".into(),arch:"x64".into(),archive:"tar.gz".into(),major:25,version:"25.0.1".into(),url:"https://github.com/adoptium/temurin25-binaries/releases/download/test/jre.tar.gz".into(),sha256:crate::sha256(b"jre")} ]}
    }
    #[test] fn exact_launch_profile_identities_for_both_targets(){
        for target in [Target::Mc26_2,Target::Mc26_3]{
            let m=manifest(target);let fabric=json!({"id":format!("fabric-loader-{}-{}",target.loader(),target.minecraft()),"inheritsFrom":target.minecraft(),"mainClass":"net.fabricmc.loader.impl.launch.knot.KnotClient","libraries":[{"name":format!("net.fabricmc:fabric-loader:{}",target.loader())}]});
            let parent=json!({"id":target.minecraft(),"mainClass":"net.minecraft.client.main.Main","javaVersion":{"majorVersion":25}});
            validate_profiles(&m,&fabric,&parent).unwrap();
            for (key,value) in [("id",json!("other")),("inheritsFrom",json!("26.4")),("mainClass",json!("other.Main")),("libraries",json!([])),("libraries",json!([{"name":"net.fabricmc:fabric-loader:0.19.3"},{"name":"net.fabricmc:fabric-loader:0.20.1"}]))]{let mut wrong=fabric.clone();wrong[key]=value;assert!(validate_profiles(&m,&wrong,&parent).is_err());}
            for (key,value) in [("id",json!("26.4")),("mainClass",json!("other.Main")),("javaVersion",json!({"majorVersion":21}))]{let mut wrong=parent.clone();wrong[key]=value;assert!(validate_profiles(&m,&fabric,&wrong).is_err());}
        }
    }
    #[test] fn managed_only_26_3_never_ignores_pack_pointers_or_manual_mods(){
        let root=tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();assert_eq!(standalone_game(root.path()).unwrap(),root.path().join("instances/default"));
        for name in ["active-modpack.json","selected-pack-instance.json","custom-mods/26.2/keep.jar","pack-instances/keep","instances/default/mods/manual.jar"]{
            let path=root.path().join(name);std::fs::create_dir_all(path.parent().unwrap()).unwrap();std::fs::write(&path,b"never delete").unwrap();
            assert!(standalone_game(root.path()).is_err());assert_eq!(std::fs::read(&path).unwrap(),b"never delete");
            std::fs::remove_file(&path).unwrap();
            // Remove only this disposable test's empty directory hierarchy.
            for dir in [root.path().join("custom-mods/26.2"),root.path().join("custom-mods"),root.path().join("pack-instances"),root.path().join("instances/default/mods")]{let _=std::fs::remove_dir(dir);}
        }
        standalone_game(root.path()).unwrap();
    }
}
