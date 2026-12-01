
package edu.persianlearningapp.remote;

public final class ContractVersion {

    public static final String CURRENT = "1.0";

    private ContractVersion() {
    }

    public static boolean isCompatible(String serverVersion) {
        return CURRENT.equals(serverVersion);
    }
}
