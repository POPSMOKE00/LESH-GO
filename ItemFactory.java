package org.example.backend.Factory;

import org.example.backend.coreLogic.Item;
import org.example.backend.coreLogic.Orderable;

public class ItemFactory {
   public static Orderable createItem(
           String name,
           float price,
           boolean active,
           String category,
           String imageURL,
           String desc) {
       return new Item(name, price, active, category, imageURL, desc);
   }
}