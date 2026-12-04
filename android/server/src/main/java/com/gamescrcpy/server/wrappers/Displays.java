package com.gamescrcpy.server.wrappers;

import android.os.Process;
import android.view.DisplayCutout;
import com.gamescrcpy.server.Log;
import com.gamescrcpy.server.device.DisplaySnapshot;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class Displays {

    public static final int AUTO_DISPLAY_ID = 0xFFFF;
    private static final int TYPE_INTERNAL = 1;
    private static final int TYPE_EXTERNAL = 2;
    private static final int TYPE_VIRTUAL = 5;
    private static final String EXTENDED_NAME = "RedmiKPad-Extended";

    record DisplayChoice(int id, int type, String name, int width, int height) {
    }

    static int preferredDisplayId(int requested, List<DisplayChoice> choices) {
        if (requested == AUTO_DISPLAY_ID) {
            int found = -1;
            for (DisplayChoice choice : choices) {
                if (choice.type() != TYPE_VIRTUAL || !EXTENDED_NAME.equals(choice.name())) {
                    continue;
                }
                if (found >= 0) {
                    return 0;
                }
                found = choice.id();
            }
            return found >= 0 ? found : 0;
        }
        final DisplayChoice physical = choices.stream().filter(choice -> choice.id() == requested)
                .findFirst().orElse(null);
        if (physical == null) {
            return preferredDisplayId(AUTO_DISPLAY_ID, choices);
        }
        if (physical.type() != TYPE_EXTERNAL) {
            return requested;
        }
        int found = -1;
        for (DisplayChoice choice : choices) {
            if (choice.type() != TYPE_VIRTUAL || !EXTENDED_NAME.equals(choice.name())
                    || choice.width() != physical.width() || choice.height() != physical.height()) {
                continue;
            }
            if (found >= 0) {
                return 0;
            }
            found = choice.id();
        }
        return found >= 0 ? found : 0;
    }

    private static Displays instance;

    private final Object global;
    private final Method getDisplayIds;
    private final Method getDisplayInfo;
    private final Fields fields;

    private Displays(Object global) throws ReflectiveOperationException {
        this.global = global;
        this.getDisplayIds = global.getClass().getMethod("getDisplayIds");
        this.getDisplayInfo = global.getClass().getMethod("getDisplayInfo", int.class);
        this.fields = new Fields(Class.forName("android.view.DisplayInfo"));
    }

    public static synchronized Displays get() throws PlatformException {
        if (instance == null) {
            try {
                final Class<?> globalClass = Class.forName("android.hardware.display.DisplayManagerGlobal");
                instance = new Displays(globalClass.getDeclaredMethod("getInstance").invoke(null));
            } catch (ReflectiveOperationException | RuntimeException e) {
                throw new PlatformException("DisplayManagerGlobal is unavailable", e);
            }
        }
        return instance;
    }

    public List<DisplaySnapshot> list() throws PlatformException {
        final List<DisplaySnapshot> displays = new ArrayList<>();
        final int[] ids;
        try {
            ids = (int[]) getDisplayIds.invoke(global);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new PlatformException("cannot list displays", e);
        }
        for (int id : ids) {
            final Object info = rawInfo(id);
            if (info != null && selectable(info)) {
                displays.add(snapshot(id, info));
            }
        }
        return displays;
    }

    public int preferredDisplayId(int requested) throws PlatformException {
        final List<DisplayChoice> choices = new ArrayList<>();
        final int[] ids;
        try {
            ids = (int[]) getDisplayIds.invoke(global);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new PlatformException("cannot list displays", e);
        }
        for (int id : ids) {
            final Object info = rawInfo(id);
            if (info == null) {
                continue;
            }
            try {
                choices.add(new DisplayChoice(id, fields.type.getInt(info), (String) fields.name.get(info),
                        fields.logicalWidth.getInt(info), fields.logicalHeight.getInt(info)));
            } catch (ReflectiveOperationException | RuntimeException e) {
                throw new PlatformException("unexpected DisplayInfo layout", e);
            }
        }
        return preferredDisplayId(requested, choices);
    }

    public DisplaySnapshot snapshot(int displayId) throws PlatformException {
        final Object info = rawInfo(displayId);
        return info == null || !selectable(info) ? null : snapshot(displayId, info);
    }

    public DisplaySnapshot snapshotOfAny(int displayId) throws PlatformException {
        final Object info = rawInfo(displayId);
        return info == null ? null : snapshot(displayId, info);
    }

    private Object rawInfo(int displayId) throws PlatformException {
        try {
            return getDisplayInfo.invoke(global, displayId);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new PlatformException("cannot read display " + displayId, e);
        }
    }

    private boolean selectable(Object info) throws PlatformException {
        try {
            return selectable(fields.type.getInt(info), fields.ownerUid.getInt(info), Process.myUid(),
                    (String) fields.name.get(info));
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new PlatformException("unexpected DisplayInfo layout", e);
        }
    }

    static boolean selectable(int type, int ownerUid, int processUid, String name) {
        return (type == TYPE_INTERNAL || type == TYPE_VIRTUAL)
                && !ownVirtualDisplay(type, ownerUid, processUid, name);
    }

    static boolean ownVirtualDisplay(int type, int ownerUid, int processUid, String name) {
        return type == TYPE_VIRTUAL && ownerUid == processUid
                && ("GameScrcpy".equals(name) || "gamescrcpy".equals(name));
    }

    private DisplaySnapshot snapshot(int displayId, Object info) throws PlatformException {
        try {
            final DisplayCutout cutout = (DisplayCutout) fields.displayCutout.get(info);
            final long refresh = refreshMilliHz(info);
            return new DisplaySnapshot(displayId, fields.logicalWidth.getInt(info), fields.logicalHeight.getInt(info),
                    fields.rotation.getInt(info), fields.layerStack.getInt(info), fields.flags.getInt(info),
                    fields.logicalDensityDpi.getInt(info), refresh, fields.state.getInt(info),
                    cutout == null ? 0 : cutout.getSafeInsetLeft(), cutout == null ? 0 : cutout.getSafeInsetTop(),
                    cutout == null ? 0 : cutout.getSafeInsetRight(), cutout == null ? 0 : cutout.getSafeInsetBottom(),
                    Math.max(refresh, peakRefreshMilliHz(info)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new PlatformException("unexpected DisplayInfo layout", e);
        }
    }

    private long peakRefreshMilliHz(Object info) {
        if (fields.supportedModes == null) {
            return 0;
        }
        try {
            long peak = 0;
            final Object modes = fields.supportedModes.get(info);
            if (modes instanceof android.view.Display.Mode[] list) {
                for (android.view.Display.Mode mode : list) {
                    peak = Math.max(peak, Math.round(mode.getRefreshRate() * 1000.0));
                }
            }
            return peak;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    private long refreshMilliHz(Object info) {
        try {
            final float hz = (float) fields.info.getMethod("getRefreshRate").invoke(info);
            if (hz > 0) {
                return Math.round(hz * 1000.0);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.d("the refresh rate is not readable through getRefreshRate: " + e);
        }
        try {
            final Object mode = fields.info.getMethod("getMode").invoke(info);
            final float hz = ((android.view.Display.Mode) mode).getRefreshRate();
            if (hz > 0) {
                return Math.round(hz * 1000.0);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.d("the refresh rate is not readable through getMode: " + e);
        }
        Log.w("this phone does not say how fast its display refreshes, so the encoder is not told a frame rate");
        return 0;
    }

    private static final class Fields {
        final Class<?> info;
        final Field logicalWidth;
        final Field logicalHeight;
        final Field rotation;
        final Field layerStack;
        final Field flags;
        final Field logicalDensityDpi;
        final Field state;
        final Field type;
        final Field ownerUid;
        final Field name;
        final Field displayCutout;
        final Field supportedModes;

        Fields(Class<?> info) throws NoSuchFieldException {
            this.info = info;
            logicalWidth = info.getDeclaredField("logicalWidth");
            logicalHeight = info.getDeclaredField("logicalHeight");
            rotation = info.getDeclaredField("rotation");
            layerStack = info.getDeclaredField("layerStack");
            flags = info.getDeclaredField("flags");
            logicalDensityDpi = info.getDeclaredField("logicalDensityDpi");
            state = info.getDeclaredField("state");
            type = info.getDeclaredField("type");
            ownerUid = info.getDeclaredField("ownerUid");
            name = info.getDeclaredField("name");
            displayCutout = info.getDeclaredField("displayCutout");
            name.setAccessible(true);
            supportedModes = optionalField(info, "supportedModes");
        }

        private static Field optionalField(Class<?> type, String name) {
            try {
                return type.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                return null;
            }
        }
    }
}
