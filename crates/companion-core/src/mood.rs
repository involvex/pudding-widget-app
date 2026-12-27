use serde::{Deserialize, Serialize};

#[derive(Clone, Copy, Debug, Default, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "lowercase")]
pub enum Mood {
    #[default]
    Idle,
    Happy,
    Hungry,
    Sleeping,
    Bored,
}

impl Mood {
    pub fn id(self) -> &'static str {
        match self {
            Self::Idle => "idle",
            Self::Happy => "happy",
            Self::Hungry => "hungry",
            Self::Sleeping => "sleeping",
            Self::Bored => "bored",
        }
    }
}
