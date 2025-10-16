package org.minhweebot.Model;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Data
public class UserDetail {
    private final long userId;
    private Set<Long> favorites = new HashSet<>();
}
