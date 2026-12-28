#![forbid(unsafe_code)]

//! Shared Rune pet drawing and care controls.

mod pet;
mod studio;

pub use pet::{PetLook, pet_stage};
pub use studio::studio_view;

use companion_core::{CareAction, Companion, Settings};

#[derive(Clone, Debug)]
pub struct ViewModel {
    pub companion: Companion,
    pub settings: Settings,
    pub now_secs: f32,
    pub show_care: bool,
}

impl ViewModel {
    pub fn look(&self) -> PetLook {
        PetLook::from_model(self)
    }
}

pub fn care_label(action: CareAction) -> &'static str {
    match action {
        CareAction::Feed => "Feed",
        CareAction::Pet => "Pet",
        CareAction::Trick => "Trick",
        CareAction::Wake => "Wake",
    }
}
