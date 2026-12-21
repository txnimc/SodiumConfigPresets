package ol1v3.sodiumconfigpresets;

import ol1v3.sodiumconfigpresets.preset.GpuTier;

/** The graphics card the game renders with, as the driver names it. Only read once the game's renderer is up. */
public record Gpu(String renderer, String vendor, boolean integrated) {
    private static Gpu current;

    public static Gpu current() {
        if (current == null) {
            try {
                //? if >=26.4 {
                var info = com.mojang.blaze3d.systems.RenderSystem.getDevice().getDeviceInfo();
                current = new Gpu(info.name(), info.vendorName(), info.type() == com.mojang.renderpearl.api.device.DeviceType.INTEGRATED);
                //?} else if >=1.21.5 {
                /*var device = com.mojang.blaze3d.systems.RenderSystem.getDevice();
                current = new Gpu(device.getRenderer(), device.getVendor(), false);
                *///?} else {
                /*current = new Gpu(com.mojang.blaze3d.platform.GlUtil.getRenderer(), com.mojang.blaze3d.platform.GlUtil.getVendor(), false);
                *///?}
            } catch (RuntimeException | LinkageError e) {
                SodiumConfigPresets.LOG.warn("Could not read the graphics card's name: {}", e.toString());
                current = new Gpu("", "", false);
            }
        }
        return current;
    }

    public GpuTier tier() {
        return GpuTier.of(renderer, vendor, integrated);
    }

    /** The name without the bus and instruction set OpenGL adds ("/PCIe/SSE2"). */
    public String name() {
        String name = renderer == null ? "" : renderer;
        int slash = name.indexOf('/');
        return (slash > 0 ? name.substring(0, slash) : name).trim();
    }
}
