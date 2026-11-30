/*
 * libbmd.so: the few kernel calls Button Mapper's root service makes that Java can't,
 * for com.deflight.buttonmapper.root.Native. Freestanding (no libc, raw EABI system calls),
 * so it loads on the head unit's Dalvik with nothing else.
 *   open/close/read     an input device (/dev/input/eventN), one 16-byte event per read
 *   grab                EVIOCGRAB: the device's events come only to us (released when the fd closes)
 *   name/id/keyBits     EVIOCGNAME, EVIOCGID, EVIOCGBIT(EV_KEY): to make an identical copy
 *   uinput/emit/destroy a copy of the device through /dev/uinput, and its events; the copy's
 *                       phys is "deflight-bm" so a rescan can tell it from the car's own
 * Every call returns >= 0 or -errno.
 */
typedef unsigned char u8;
typedef unsigned short u16;
typedef int s32;
typedef unsigned int u32;

/* ---- system calls (ARM EABI: number in r7, svc 0) ---- */
static long sys3(long n, long a, long b, long c) {
    register long r0 __asm__("r0") = a;
    register long r1 __asm__("r1") = b;
    register long r2 __asm__("r2") = c;
    register long r7 __asm__("r7") = n;
    __asm__ volatile("svc 0" : "+r"(r0) : "r"(r1), "r"(r2), "r"(r7) : "memory");
    return r0;
}
#define SYS_read 3
#define SYS_write 4
#define SYS_open 5
#define SYS_close 6
#define SYS_ioctl 54

/* ---- ioctl numbers (asm-generic ioctl.h: dir<<30 | size<<16 | type<<8 | nr) ---- */
#define IOC(d, t, n, s) ((u32)(d) << 30 | (u32)(s) << 16 | (u32)(t) << 8 | (u32)(n))
#define EVIOCGRAB IOC(1, 'E', 0x90, 4)
#define EVIOCGID IOC(2, 'E', 0x02, 8)
#define EVIOCGNAME(len) IOC(2, 'E', 0x06, len)
#define EVIOCGBIT(ev, len) IOC(2, 'E', 0x20 + (ev), len)
#define UI_DEV_CREATE IOC(0, 'U', 1, 0)
#define UI_DEV_DESTROY IOC(0, 'U', 2, 0)
#define UI_SET_EVBIT IOC(1, 'U', 100, 4)
#define UI_SET_KEYBIT IOC(1, 'U', 101, 4)
#define UI_SET_PHYS IOC(1, 'U', 108, 4)
#define EV_SYN 0
#define EV_KEY 1
#define KEY_BYTES 96   /* KEY_MAX 0x2ff */
#define O_RDONLY 0
#define O_WRONLY 1
#define O_RDWR 2
#define O_NONBLOCK 04000
#define O_CLOEXEC 02000000

/* ---- JNI, just what's used: JNIEnv is a pointer to the function table ---- */
typedef void *jobject;
typedef void **JNIEnv;   /* (*env)[i]: the i-th function */
#define JNI_GetArrayLength 171
#define JNI_GetByteArrayRegion 200
#define JNI_GetIntArrayRegion 203
#define JNI_SetByteArrayRegion 208
#define JNI_SetIntArrayRegion 211
typedef s32 (*GetArrayLength_t)(JNIEnv *, jobject);
typedef void (*GetByteArrayRegion_t)(JNIEnv *, jobject, s32, s32, void *);
typedef void (*SetByteArrayRegion_t)(JNIEnv *, jobject, s32, s32, const void *);
#define FN(env, i, t) ((t)((*(env))[i]))

static s32 alen(JNIEnv *e, jobject a) { return FN(e, JNI_GetArrayLength, GetArrayLength_t)(e, a); }
static void bget(JNIEnv *e, jobject a, s32 n, void *buf) { FN(e, JNI_GetByteArrayRegion, GetByteArrayRegion_t)(e, a, 0, n, buf); }
static void bset(JNIEnv *e, jobject a, s32 n, const void *buf) { FN(e, JNI_SetByteArrayRegion, SetByteArrayRegion_t)(e, a, 0, n, buf); }
static void iget(JNIEnv *e, jobject a, s32 n, void *buf) { FN(e, JNI_GetIntArrayRegion, GetByteArrayRegion_t)(e, a, 0, n, buf); }
static void iset(JNIEnv *e, jobject a, s32 n, const void *buf) { FN(e, JNI_SetIntArrayRegion, SetByteArrayRegion_t)(e, a, 0, n, buf); }

static void zero(void *p, u32 n) { u8 *b = p; while (n--) *b++ = 0; }

#define J(name) __attribute__((visibility("default"))) s32 Java_com_deflight_buttonmapper_root_Native_##name

/* path: a NUL-terminated byte array */
J(open)(JNIEnv *e, jobject cls, jobject path, s32 flags) {
    char p[256];
    s32 n = alen(e, path);
    if (n <= 0 || n >= (s32)sizeof p) return -22;
    bget(e, path, n, p);
    p[n] = 0;
    return (s32)sys3(SYS_open, (long)p, flags | O_CLOEXEC, 0);
}

J(close)(JNIEnv *e, jobject cls, s32 fd) { return (s32)sys3(SYS_close, fd, 0, 0); }

J(grab)(JNIEnv *e, jobject cls, s32 fd, s32 on) { return (s32)sys3(SYS_ioctl, fd, EVIOCGRAB, on); }

/* the device's name into out; its length without the NUL */
J(name)(JNIEnv *e, jobject cls, s32 fd, jobject out) {
    char b[128];
    zero(b, sizeof b);
    s32 r = (s32)sys3(SYS_ioctl, fd, EVIOCGNAME(sizeof b - 1), (long)b);
    if (r < 0) return r;
    s32 n = 0;
    while (n < (s32)sizeof b && b[n]) n++;
    s32 cap = alen(e, out);
    if (n > cap) n = cap;
    bset(e, out, n, b);
    return n;
}

/* out: bustype, vendor, product, version */
J(id)(JNIEnv *e, jobject cls, s32 fd, jobject out) {
    u16 v[4];
    s32 r = (s32)sys3(SYS_ioctl, fd, EVIOCGID, (long)v);
    if (r < 0) return r;
    s32 w[4] = { v[0], v[1], v[2], v[3] };
    iset(e, out, 4, w);
    return 0;
}

/* the EV_KEY bitmap (96 bytes) into out */
J(keyBits)(JNIEnv *e, jobject cls, s32 fd, jobject out) {
    u8 b[KEY_BYTES];
    zero(b, sizeof b);
    s32 r = (s32)sys3(SYS_ioctl, fd, EVIOCGBIT(EV_KEY, KEY_BYTES), (long)b);
    if (r < 0) return r;
    bset(e, out, KEY_BYTES, b);
    return r;
}

/* one event (blocks): out = type, code, value; returns 16 */
J(read)(JNIEnv *e, jobject cls, s32 fd, jobject out) {
    u8 ev[16];
    s32 r = (s32)sys3(SYS_read, fd, (long)ev, 16);
    if (r != 16) return r < 0 ? r : -5;
    s32 w[3];
    w[0] = ev[8] | ev[9] << 8;
    w[1] = ev[10] | ev[11] << 8;
    w[2] = (s32)(ev[12] | ev[13] << 8 | ev[14] << 16 | (u32)ev[15] << 24);
    iset(e, out, 3, w);
    return 16;
}

/* struct uinput_user_dev: name[80], input_id (4 x u16), ff_effects_max, abs arrays (4 x 64 x s32) */
#define UDEV_SIZE (80 + 8 + 4 + 4 * 64 * 4)

/* a new device through /dev/uinput named like name (NUL-terminated bytes) with ids id[4] and the keys in keyBits */
J(uinput)(JNIEnv *e, jobject cls, jobject name, jobject id, jobject keyBits) {
    static u8 dev[UDEV_SIZE];
    u8 bits[KEY_BYTES];
    s32 ids[4];
    zero(dev, sizeof dev);
    s32 n = alen(e, name);
    if (n <= 0 || n > 79) return -22;
    bget(e, name, n, dev);
    dev[n] = 0;
    iget(e, id, 4, ids);
    for (int i = 0; i < 4; i++) { dev[80 + 2 * i] = ids[i] & 0xff; dev[81 + 2 * i] = ids[i] >> 8 & 0xff; }
    bget(e, keyBits, KEY_BYTES, bits);
    s32 fd = (s32)sys3(SYS_open, (long)"/dev/uinput", O_WRONLY | O_NONBLOCK | O_CLOEXEC, 0);
    if (fd < 0) return fd;
    s32 r = (s32)sys3(SYS_ioctl, fd, UI_SET_EVBIT, EV_KEY);
    if (r >= 0) r = (s32)sys3(SYS_ioctl, fd, UI_SET_PHYS, (long)"deflight-bm");
    for (int k = 0; r >= 0 && k < KEY_BYTES * 8; k++)
        if (bits[k >> 3] & (1 << (k & 7))) r = (s32)sys3(SYS_ioctl, fd, UI_SET_KEYBIT, k);
    if (r >= 0) r = (s32)sys3(SYS_write, fd, (long)dev, UDEV_SIZE);
    if (r >= 0) r = (s32)sys3(SYS_ioctl, fd, UI_DEV_CREATE, 0);
    if (r < 0) { sys3(SYS_close, fd, 0, 0); return r; }
    return fd;
}

/* one event to a uinput device (the kernel stamps the time) */
J(emit)(JNIEnv *e, jobject cls, s32 fd, s32 type, s32 code, s32 value) {
    u8 ev[16];
    zero(ev, sizeof ev);
    ev[8] = type & 0xff; ev[9] = type >> 8 & 0xff;
    ev[10] = code & 0xff; ev[11] = code >> 8 & 0xff;
    ev[12] = value & 0xff; ev[13] = value >> 8 & 0xff; ev[14] = value >> 16 & 0xff; ev[15] = (u32)value >> 24 & 0xff;
    s32 r = (s32)sys3(SYS_write, fd, (long)ev, 16);
    return r == 16 ? 0 : r < 0 ? r : -5;
}

J(destroy)(JNIEnv *e, jobject cls, s32 fd) {
    sys3(SYS_ioctl, fd, UI_DEV_DESTROY, 0);
    return (s32)sys3(SYS_close, fd, 0, 0);
}
