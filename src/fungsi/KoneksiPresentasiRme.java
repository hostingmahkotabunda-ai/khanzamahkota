package fungsi;

import java.lang.reflect.Proxy;
import java.sql.Connection;

/** Empty JDBC facade, used only in the separate presentation JVM. No driver/network access. */
public final class KoneksiPresentasiRme {
    public static final String PROPERTY = "khanza.presentasi.rme";
    private KoneksiPresentasiRme() {}

    public static boolean aktif() {
        return Boolean.getBoolean(PROPERTY);
    }

    public static Connection kosong() {
        return (Connection) kosong(Connection.class);
    }

    private static Object kosong(final Class<?> type) {
        return Proxy.newProxyInstance(KoneksiPresentasiRme.class.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            String name = method.getName();
            Class<?> result = method.getReturnType();
            if (name.equals("toString")) return "Koneksi presentasi RME (tanpa database)";
            if (name.equals("hashCode")) return System.identityHashCode(proxy);
            if (name.equals("equals")) return proxy == args[0];
            if (name.equals("isReadOnly") || name.equals("isValid")) return true;
            if (name.equals("getUpdateCount")) return -1;
            if (name.equals("getAutoCommit")) return true;
            if (name.equals("getDatabaseProductName")) return "MySQL";
            if (name.equals("getDatabaseProductVersion")) return "8.0";
            if (name.equals("getWarnings")) return null;
            if (result == String.class) return "";
            if (result == boolean.class) return false;
            if (result == int.class) return 0;
            if (result == long.class) return 0L;
            if (result == double.class) return 0D;
            if (result == float.class) return 0F;
            if (result == short.class) return (short) 0;
            if (result == byte.class) return (byte) 0;
            if (result == java.math.BigDecimal.class) return java.math.BigDecimal.ZERO;
            if (result.isArray()) return java.lang.reflect.Array.newInstance(result.getComponentType(), 0);
            if (result.isInterface() && result.getName().startsWith("java.sql.")) return kosong(result);
            return null;
        });
    }
}
