package com.adventureprefix.storage;

import com.adventureprefix.model.CustomPrefix;
import com.adventureprefix.model.Entitlement;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence abstraction. All implementations store templates verbatim (lossless, UTF-8) and
 * use parameterised statements; the storage layer never parses colour markup.
 */
public interface StorageProvider {

    void init() throws Exception;

    void close();

    void saveEntitlement(Entitlement entitlement);

    Optional<Entitlement> getEntitlement(UUID owner);

    Collection<Entitlement> getAllEntitlements();

    void deleteEntitlement(UUID owner);

    void saveCustomPrefix(CustomPrefix prefix);

    Optional<CustomPrefix> getCustomPrefix(UUID player);

    Collection<CustomPrefix> getAllCustomPrefixes();

    void deleteCustomPrefix(UUID player);
}
