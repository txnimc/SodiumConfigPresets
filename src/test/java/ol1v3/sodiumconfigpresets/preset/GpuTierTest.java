package ol1v3.sodiumconfigpresets.preset;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GpuTierTest {
    private static void tier(GpuTier expected, String renderer, String vendor) {
        assertEquals(expected, GpuTier.of(renderer, vendor, false), renderer);
    }

    @Test
    void nvidiaDesktop() {
        tier(GpuTier.HIGH, "NVIDIA GeForce RTX 4070/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.HIGH, "NVIDIA GeForce RTX 3080 Ti/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.HIGH, "NVIDIA GeForce RTX 4060 Ti/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.HIGH, "NVIDIA GeForce RTX 5090", "NVIDIA");
        tier(GpuTier.HIGH, "NVIDIA GeForce RTX 2080 Ti/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.MID, "NVIDIA GeForce RTX 4060/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.MID, "NVIDIA GeForce RTX 3060/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.MID, "NVIDIA GeForce RTX 2070 SUPER/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.MID, "NVIDIA GeForce GTX 1660 SUPER/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.MID, "NVIDIA GeForce GTX 1060 6GB/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.MID, "NVIDIA GeForce GTX 1650 SUPER/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.LOW, "NVIDIA GeForce GTX 1650/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.LOW, "NVIDIA GeForce GTX 1050 Ti/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.LOW, "GeForce GTX 970/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.LOW, "NVIDIA GeForce GT 1030/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.HIGH, "NVIDIA RTX A4000/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.HIGH, "NVIDIA RTX 4000 Ada Generation/PCIe/SSE2", "NVIDIA Corporation");
    }

    @Test
    void nvidiaLaptop() {
        tier(GpuTier.HIGH, "NVIDIA GeForce RTX 4080 Laptop GPU/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.MID, "NVIDIA GeForce RTX 4070 Laptop GPU/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.MID, "NVIDIA GeForce RTX 3060 Laptop GPU/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.LOW, "NVIDIA GeForce RTX 3050 Laptop GPU/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.LOW, "NVIDIA GeForce GTX 1650 with Max-Q Design/PCIe/SSE2", "NVIDIA Corporation");
        tier(GpuTier.LOW, "NVIDIA GeForce MX450/PCIe/SSE2", "NVIDIA Corporation");
    }

    @Test
    void amd() {
        tier(GpuTier.HIGH, "AMD Radeon RX 7900 XTX", "ATI Technologies Inc.");
        tier(GpuTier.HIGH, "AMD Radeon RX 6800 XT", "ATI Technologies Inc.");
        tier(GpuTier.HIGH, "AMD Radeon RX 9070 XT", "ATI Technologies Inc.");
        tier(GpuTier.HIGH, "AMD Radeon RX 7700 XT", "ATI Technologies Inc.");
        tier(GpuTier.MID, "AMD Radeon RX 6600", "ATI Technologies Inc.");
        tier(GpuTier.MID, "AMD Radeon RX 7600", "ATI Technologies Inc.");
        tier(GpuTier.MID, "Radeon RX 580 Series", "ATI Technologies Inc.");
        tier(GpuTier.MID, "AMD Radeon RX 5700 XT", "ATI Technologies Inc.");
        tier(GpuTier.LOW, "AMD Radeon RX 6500 XT", "ATI Technologies Inc.");
        tier(GpuTier.LOW, "Radeon RX 560 Series", "ATI Technologies Inc.");
        tier(GpuTier.MID, "AMD Radeon RX 6800M", "ATI Technologies Inc.");
        tier(GpuTier.MID, "AMD Radeon RX 7600S", "ATI Technologies Inc.");
        tier(GpuTier.LOW, "AMD Radeon(TM) Graphics", "ATI Technologies Inc.");
        tier(GpuTier.LOW, "AMD Radeon 780M Graphics", "ATI Technologies Inc.");
        tier(GpuTier.LOW, "AMD Radeon(TM) Vega 8 Graphics", "ATI Technologies Inc.");
        tier(GpuTier.LOW, "AMD Custom GPU 0405 (radeonsi, vangogh, LLVM 15.0.7, DRM 3.54)", "AMD");
    }

    @Test
    void intelAppleAndOthers() {
        tier(GpuTier.LOW, "Intel(R) UHD Graphics 620", "Intel");
        tier(GpuTier.LOW, "Intel(R) Iris(R) Xe Graphics", "Intel");
        tier(GpuTier.LOW, "Intel(R) Arc(TM) Graphics", "Intel");
        tier(GpuTier.MID, "Intel(R) Arc(TM) A770 Graphics", "Intel");
        tier(GpuTier.MID, "Intel(R) Arc(TM) B580 Graphics", "Intel");
        tier(GpuTier.LOW, "Intel(R) Arc(TM) A380 Graphics", "Intel");
        tier(GpuTier.LOW, "Apple M1", "Apple");
        tier(GpuTier.MID, "Apple M3", "Apple");
        tier(GpuTier.MID, "Apple M2 Pro", "Apple");
        tier(GpuTier.HIGH, "Apple M3 Max", "Apple");
        tier(GpuTier.LOW, "llvmpipe (LLVM 15.0.7, 256 bits)", "Mesa");
        tier(GpuTier.LOW, "Qualcomm(R) Adreno(TM) X1-85 GPU", "Qualcomm");
        tier(GpuTier.MID, "Some Future GPU 9000", "Unknown");
        assertEquals(GpuTier.LOW, GpuTier.of("Some Future GPU 9000", "Unknown", true));
        tier(GpuTier.MID, "", "");
    }
}
