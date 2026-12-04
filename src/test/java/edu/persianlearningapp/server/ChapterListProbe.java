package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.List;
import edu.persianlearningapp.shared.ContractVersion;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;

public final class ChapterListProbe {
    private ChapterListProbe() {
    }

    public static void main(String[] args) throws Exception {
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);
        String version = service.getContractVersion();
        if (!ContractVersion.isCompatible(version)) {
            throw new IllegalStateException("Incompatible server version: " + version);
        }
        List<UC1ChapterDTO> chapters = service.listChapters();
        System.out.printf("RMI chapter list received: %d chapter(s), contract %s%n",
                chapters.size(), version);
    }
}
