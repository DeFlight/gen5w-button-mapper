package com.deflight.buttonmapper;

/**
 * The NEMESIS version (replaces the HMG-API version's Platform.java when nemesis/build.sh
 * builds the app): settings and car calls go to Button Mapper's own root service
 * (nemesis/root, socket @deflight.buttonmapper), which also sees the star keys' presses.
 */
final class Platform {
    private Platform() {}

    static final boolean NEMESIS = true;
    static final String SOCKET = "deflight.buttonmapper";
    static final String SERVICE = "Button Mapper's service";
}
