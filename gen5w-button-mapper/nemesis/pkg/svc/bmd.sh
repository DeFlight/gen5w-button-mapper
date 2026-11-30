#!/system/bin/sh
# Button Mapper's root service (nemesis/root): the car's buttons, the owner's settings, and
# what the app asks of the car. Runs as root under NEMESIS's service manager (mode=restart).
D=${0%/svc/*}
case "$D" in /*) ;; *) D=/data/nemesis/apps/deflight.buttonmapper ;; esac
export CLASSPATH=$D/bin/bmd.jar
exec app_process /system/bin com.deflight.buttonmapper.root.Bmd $D/lib/libbmd.so
