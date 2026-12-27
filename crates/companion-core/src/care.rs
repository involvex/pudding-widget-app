use serde::{Deserialize, Serialize};

#[derive(Clone, Copy, Debug, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "lowercase")]
pub enum CareAction {
    Feed,
    Pet,
    Trick,
    Wake,
}

impl CareAction {
    pub fn xp(self) -> u32 {
        match self {
            Self::Feed => 10,
            Self::Pet => 5,
            Self::Trick => 25,
            Self::Wake => 1,
        }
    }

    pub fn hunger_delta(self) -> i16 {
        match self {
            Self::Feed => -28,
            Self::Pet | Self::Trick | Self::Wake => 0,
        }
    }

    pub fn reaction_secs(self) -> f32 {
        match self {
            Self::Trick => 0.9,
            Self::Feed => 0.8,
            Self::Pet => 0.7,
            Self::Wake => 0.5,
        }
    }
}
