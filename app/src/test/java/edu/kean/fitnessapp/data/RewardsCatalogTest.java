package edu.kean.fitnessapp.data;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class RewardsCatalogTest {
    @Test
    public void offersHaveUniqueIdsAndPositiveCosts() {
        Set<String> ids = new HashSet<>();
        assertFalse(RewardsCatalog.allOffers().isEmpty());
        for (RewardsCatalog.Offer offer : RewardsCatalog.allOffers()) {
            assertTrue(ids.add(offer.id));
            assertTrue(offer.pointsCost > 0);
            assertTrue(offer.discountPercent > 0 && offer.discountPercent < 100);
            assertSame(offer, RewardsCatalog.findById(offer.id));
        }
    }

    @Test
    public void unknownOffersAreRejectedByCatalog() {
        assertNull(RewardsCatalog.findById(null));
        assertNull(RewardsCatalog.findById("nonexistent"));
    }
}
