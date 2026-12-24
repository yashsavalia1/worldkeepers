package dev.worldkeepers.client.storage;

import dev.worldkeepers.storage.Storage;

public final class StorageClient {
    private StorageClient() {}

    public static void init() {
        if (Storage.loaded("reinfchest")) ChestLooks.init();
        if (System.getProperty("harness.out") != null && Storage.loaded("reinfchest") && Storage.loaded("toms_storage")) StorageScenes.init();
    }
}
