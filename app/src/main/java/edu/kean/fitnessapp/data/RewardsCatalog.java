package edu.kean.fitnessapp.data;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Static, illustrative rewards; these are NOT codes accepted by any retailer. */
public final class RewardsCatalog {
    public static final class Offer {
        public final String id;
        public final String title;
        public final String description;
        public final int pointsCost;
        public final int discountPercent;

        private Offer(String id, String title, String description,
                      int pointsCost, int discountPercent) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.pointsCost = pointsCost;
            this.discountPercent = discountPercent;
        }
    }

    private static final List<Offer> OFFERS = Collections.unmodifiableList(Arrays.asList(
            new Offer("protein_5", "Protein powder", "5% off an example protein powder purchase", 100, 5),
            new Offer("creatine_10", "Creatine", "10% off an example creatine purchase", 250, 10),
            new Offer("hydration_10", "Hydration and recovery", "10% off an example electrolyte product", 250, 10),
            new Offer("supplements_15", "Workout supplements", "15% off an example eligible supplement", 500, 15)
    ));

    private RewardsCatalog() { }

    public static List<Offer> allOffers() {
        return OFFERS;
    }

    public static Offer findById(String id) {
        if (id == null) return null;
        for (Offer offer : OFFERS) {
            if (offer.id.equals(id)) return offer;
        }
        return null;
    }
}
