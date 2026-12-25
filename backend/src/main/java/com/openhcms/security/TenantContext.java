package com.openhcms.security;

/**
 * Request-scoped holder for verified tenant and actor identity.
 * Always cleared in a finally block inside {@link JwtAuthenticationFilter}.
 */
public final class TenantContext {

    private static final ThreadLocal<Context> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Long userId, Long organizationId, boolean platformAdmin) {
        CURRENT.set(new Context(userId, organizationId, platformAdmin));
    }

    public static Long getUserId() {
        Context ctx = CURRENT.get();
        return ctx != null ? ctx.userId() : null;
    }

    public static Long getOrganizationId() {
        Context ctx = CURRENT.get();
        return ctx != null ? ctx.organizationId() : null;
    }

    public static boolean isPlatformAdmin() {
        Context ctx = CURRENT.get();
        return ctx != null && ctx.platformAdmin();
    }

    public static void clear() {
        CURRENT.remove();
    }

    private record Context(Long userId, Long organizationId, boolean platformAdmin) {
    }
}
