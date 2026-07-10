package hu.mindtechapps.foodorder.domain;

public enum Role {
    CUSTOMER,
    RESTAURANT_OWNER;

    public String authority() {
        return "ROLE_" + name();
    }
}
