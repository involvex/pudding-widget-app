use serde::{Deserialize, Serialize};

#[derive(Clone, Copy, Debug, Default, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "lowercase")]
pub enum CompanionKind {
    #[default]
    Pudding,
    Biscuit,
    Momo,
    Byte,
}

impl CompanionKind {
    pub const ALL: [Self; 4] = [Self::Pudding, Self::Biscuit, Self::Momo, Self::Byte];

    pub fn id(self) -> &'static str {
        match self {
            Self::Pudding => "pudding",
            Self::Biscuit => "biscuit",
            Self::Momo => "momo",
            Self::Byte => "byte",
        }
    }

    pub fn display_name(self) -> &'static str {
        match self {
            Self::Pudding => "Pudding",
            Self::Biscuit => "Biscuit",
            Self::Momo => "Momo",
            Self::Byte => "Byte",
        }
    }

    pub fn from_id(id: &str) -> Self {
        match id {
            "biscuit" | "coco" => Self::Biscuit,
            "momo" | "mimi" => Self::Momo,
            "byte" => Self::Byte,
            _ => Self::Pudding,
        }
    }
}
