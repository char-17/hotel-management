package com.hotel_management.service;

import org.springframework.dao.OptimisticLockingFailureException;

/* Edits carry the version of the record they started from. If somebody saved the record meanwhile, the
   edit is refused (409) instead of silently overwriting the other person's change, which is what
   happened before: the version sent by the client was ignored */
final class VersionCheck {

    private VersionCheck() {
    }

    /* A request without a version (an older or simpler client) is not checked */
    static void requireCurrent(Long sentVersion, Long storedVersion) {
        if (sentVersion != null && !sentVersion.equals(storedVersion)) {
            throw new OptimisticLockingFailureException("Stale version " + sentVersion + ", stored " + storedVersion);
        }
    }
}
