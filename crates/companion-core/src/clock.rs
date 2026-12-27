use std::time::{SystemTime, UNIX_EPOCH};

use chrono::{Local, Timelike};

pub trait Clock {
    fn unix_secs(&self) -> i64;
    fn hour(&self) -> u8;
}

#[derive(Clone, Copy, Debug, Default)]
pub struct SystemClock;

impl Clock for SystemClock {
    fn unix_secs(&self) -> i64 {
        SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .map(|d| d.as_secs() as i64)
            .unwrap_or(0)
    }

    fn hour(&self) -> u8 {
        Local::now().hour().min(23) as u8
    }
}

/// Fixed clock for tests.
#[derive(Clone, Copy, Debug)]
pub struct FixedClock {
    pub unix_secs: i64,
    pub hour: u8,
}

impl Clock for FixedClock {
    fn unix_secs(&self) -> i64 {
        self.unix_secs
    }

    fn hour(&self) -> u8 {
        self.hour.min(23)
    }
}
