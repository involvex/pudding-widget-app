package com.involvex.pet.domain

enum class PetState {
    IDLE, HUNGRY, SLEEPING, HAPPY, BORED, SICK, WORRIED
}

enum class PetTrigger {
    FEED,
    PET,
    WAKE_UP,
    GO_TO_SLEEP,
    BATTERY_LOW,
    WEATHER_STORM,
    WEATHER_SUNNY
}
