package com.pathkindled.skill;

@FunctionalInterface
public interface Owned {
    boolean has(String node);

    default Owned with(String node) {
        return name -> name.equals(node) || has(name);
    }

    default Owned without(String node) {
        return name -> !name.equals(node) && has(name);
    }
}
