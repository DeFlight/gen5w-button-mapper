package com.deflight.buttonmapper.root;

/** libbmd.so (nemesis/native/bmd.c): the kernel calls Java can't make. Each returns >= 0 or -errno. */
final class Native {
    private Native() {}

    static final int O_RDONLY = 0;

    static native int open(byte[] path, int flags);
    static native int close(int fd);
    static native int grab(int fd, int on);
    static native int name(int fd, byte[] out);
    static native int id(int fd, int[] out4);
    static native int keyBits(int fd, byte[] out96);
    /** blocks for one event: out = type, code, value */
    static native int read(int fd, int[] out3);
    static native int uinput(byte[] name, int[] id4, byte[] keyBits96);
    static native int emit(int fd, int type, int code, int value);
    static native int destroy(int fd);

    static byte[] z(String s) {
        try {
            byte[] b = s.getBytes("UTF-8");
            byte[] r = new byte[b.length + 1];
            System.arraycopy(b, 0, r, 0, b.length);
            return r;
        } catch (java.io.UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
    }
}
