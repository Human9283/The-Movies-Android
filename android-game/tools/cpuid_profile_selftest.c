/*
 * Host-side regression test for the Android-safe guest CPUID fallback.
 *
 * Compile this against the patched pcrecomp recomp_types.h on a non-MSVC host.
 * The test deliberately runs on the build machine: it verifies the emulated
 * x86 contract, not the host processor's feature set.
 */
#include <stdint.h>
#include <stdio.h>

#include "recomp_types.h"

uint32_t g_eax, g_ebx, g_ecx, g_edx;

static int fail(const char *what) {
    fprintf(stderr, "CPUID self-test failed: %s\n", what);
    return 1;
}

int main(void) {
    CPUID_impl(0, 0, 0, 0);
    if (g_eax != 1u) return fail("leaf 0 maximum basic leaf");
    if (g_ebx != 0x756E6547u || g_edx != 0x49656E69u || g_ecx != 0x6C65746Eu)
        return fail("leaf 0 vendor string");

    CPUID_impl(1, 0, 0, 0);
    if (g_eax != 0x000006A0u) return fail("leaf 1 deterministic signature");
    if (g_ecx != 0) return fail("leaf 1 must not advertise SSE3/SSSE3/SSE4/AVX");
    if (g_edx != 0x01800011u) return fail("leaf 1 must retain only FPU/TSC/MMX/FXSR");
    if (g_edx & ((1u << 25) | (1u << 26))) return fail("leaf 1 must not advertise SSE/SSE2");

    g_cpuid_signature = 0x000006B1u;
    CPUID_impl(1, 0, 0, 0);
    if (g_eax != 0x000006B1u) return fail("explicit guest signature override");
    g_cpuid_signature = 0;

    g_cpuid_edx1 = ~(1u << 23);
    CPUID_impl(1, 0, 0, 0);
    if (g_edx & (1u << 23)) return fail("leaf 1 feature mask");
    g_cpuid_edx1 = 0xFFFFFFFFu;

    CPUID_impl(7, 0, 0, 0);
    if (g_eax || g_ebx || g_ecx || g_edx) return fail("unknown basic leaves must be zero");

    CPUID_impl(0x80000000u, 0, 0, 0);
    if (g_eax != 0x80000001u || g_ebx || g_ecx || g_edx)
        return fail("maximum extended leaf");

    CPUID_impl(0x80000001u, 0, 0, 0);
    if (g_eax || g_ebx || g_ecx || g_edx) return fail("3DNow!/extended feature bits");

    puts("CPUID self-test passed: deterministic x86 fallback, no unsupported SIMD");
    return 0;
}
