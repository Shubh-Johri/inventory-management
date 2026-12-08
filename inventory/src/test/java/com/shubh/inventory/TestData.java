package com.shubh.inventory;

import com.shubh.inventory.model.Product;
import com.shubh.inventory.model.Role;
import com.shubh.inventory.model.User;

import java.math.BigDecimal;

public final class TestData {

    private TestData() { }

    public static Product product(int id, String name, String sku,
                                  String price, int quantity, int reorderLevel) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        p.setSku(sku);
        p.setPrice(new BigDecimal(price));
        p.setQuantity(quantity);
        p.setReorderLevel(reorderLevel);
        return p;
    }

    public static User user(int id, String username, Role role) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        u.setRole(role);
        return u;
    }
}