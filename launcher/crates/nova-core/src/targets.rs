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
        let root=tempfile::tempdir().unwrap();let old=Target::Mc26_2.workspace(root.path());let new=Target::Mc26_3.workspace(root.path());
        assert_eq!(old,root.path());assert_ne!(old,new);
        for name in ["installed.json","settings.json","instances/default/saves/keep","custom-mods/26.2/keep"]{
            let file=old.join(name);std::fs::create_dir_all(file.parent().unwrap()).unwrap();std::fs::write(&file,b"26.2 unchanged").unwrap();
            assert!(!new.join(name).exists());
        }
        assert_eq!(Target::Mc26_2.loader(),"0.19.3");assert_eq!(Target::Mc26_3.loader(),"0.20.1");
    }
}
