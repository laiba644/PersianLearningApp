package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.LearningMode;

public final class ChapterMaterialsRmiCheck {
    private ChapterMaterialsRmiCheck() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1 || args.length > 2) {
            throw new IllegalArgumentException("Supply a chapter ID and optionally a component ID.");
        }

        int chapterId = Integer.parseInt(args[0]);
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);

        System.out.printf("Chapter structure: %d component(s)%n", service.getStructure(chapterId).size());
        System.out.printf("Configured components: %d%n", service.listConfiguredComponents(chapterId).size());
        System.out.printf("Admin glossary: %d entry/entries%n", service.listForAdmin(chapterId).size());
        System.out.printf("Learner study glossary: %d entry/entries%n",
                service.listForLearner(chapterId, LearningMode.STUDY).size());

        if (args.length == 2) {
            int componentId = Integer.parseInt(args[1]);
            System.out.println(service.getContent(chapterId, componentId) == null
                    ? "No saved content for this component."
                    : "Component content received.");
        }

        try {
            service.getContent(chapterId, 0);
            throw new IllegalStateException("The server accepted component ID 0.");
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.VALIDATION) {
                throw failure;
            }
        }
        System.out.println("Invalid component ID rejected.");
    }
}
