package com.deflight.buttonmapper;

/**
 * Which build this is. The HMG-API version (this file) gets its buttons and settings from
 * HMG-API; the NEMESIS version (nemesis/app/Platform.java replaces this file) from its own
 * root service, which also sees the star keys' presses itself.
 */
final class Platform {
    private Platform() {}

    static final boolean NEMESIS = false;
    /** the abstract socket the settings go through */
    static final String SOCKET = "hmgapid";
    /** what the owner is told can't be reached */
    static final String SERVICE = "HMG-API";
}
