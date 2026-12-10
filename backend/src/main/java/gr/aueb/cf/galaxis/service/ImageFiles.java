package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

// Η παλιά εικόνα σβήνεται μόνο αν περάσει το commit· η νέα, μόνο αν δεν περάσει.
@Component
@RequiredArgsConstructor
public class ImageFiles {
    private final IFileStorageService fileStorageService;

    public String replace(String oldPath, MultipartFile file, String field) throws EntityInvalidArgumentException {
        String newPath = fileStorageService.storeImage(file, field);
        afterCompletion(oldPath, newPath);
        return newPath;
    }

    public void remove(String oldPath) {
        afterCompletion(oldPath, null);
    }

    private void afterCompletion(String deleteOnCommit, String deleteOnRollback) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                String path = status == STATUS_COMMITTED ? deleteOnCommit : deleteOnRollback;
                if (path != null) {
                    fileStorageService.delete(path);
                }
            }
        });
    }
}
