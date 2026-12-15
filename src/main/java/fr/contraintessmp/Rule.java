package fr.contraintessmp;

public record Rule(String id, String name, int level, String description, Enforcement enforcement) {
    public enum Enforcement { MANUAL, NO_SPRINT, NO_JUMP, SLOWNESS, BLINDNESS, NO_SHIELD, LOW_HEALTH, BLOCK }
}
