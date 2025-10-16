package org.minhweebot.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.sun.tools.jconsole.JConsoleContext;
import lombok.extern.log4j.Log4j2;
import org.minhweebot.Model.UserDetail;

import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Log4j2
public class DataManager {
    // The primary data store (fast for user ID lookups)
    private Map<Long, UserDetail> userProfiles = new ConcurrentHashMap<>();

    // --- THE OPTIMIZATION: A REVERSE INDEX ---
    // Key: Favorite ID, Value: List of User IDs who have this favorite
    // This makes reverse lookups instant.
    private Map<Long, List<Long>> favoriteIndex = new ConcurrentHashMap<>();

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final File dataFile = new File("userdata.json");

    public DataManager() {
        log.info("Data file location: {}", dataFile.getAbsolutePath());
        loadData();
    }

    public UserDetail getUserProfile(long userId) {
        return userProfiles.computeIfAbsent(userId, id -> new UserDetail(id));
    }

    // --- NEW OPTIMIZED LOOKUP METHOD ---
    public List<Long> findUserIdsByFavorite(long favoriteId) {
        // This is now an instant O(1) lookup.
        // We return the list directly, or an empty list if no one has this favorite.
        return favoriteIndex.getOrDefault(favoriteId, new ArrayList<>());
    }

    // --- MUST UPDATE METHODS THAT MODIFY FAVORITES ---
    // We need to create methods that update BOTH the profile and the index.

    public void addFavorite(long userId, long favoriteId) {
        UserDetail profile = getUserProfile(userId);
        synchronized (profile) {
            if (profile.getFavorites().add(favoriteId)) {
                favoriteIndex.computeIfAbsent(favoriteId, k -> new CopyOnWriteArrayList<>()).add(userId);
            }
        }
    }

    public void removeFavorite(long userId, long favoriteId) {
        UserDetail profile = getUserProfile(userId);
        synchronized (profile) {
            if (profile.getFavorites().remove(favoriteId)) {
                List<Long> users = favoriteIndex.get(favoriteId);
                if (users != null) {
                    users.remove(userId);
                }
            }
        }
    }

    public void saveData() {
        try (Writer writer = new FileWriter(dataFile)) {
            gson.toJson(userProfiles.values(), writer);
            log.info("Successfully saved data for {} users to {}.", userProfiles.size(), dataFile.getName());
        } catch (IOException e) {
            log.error("Failed to save user data!", e);
        }
    }

    private void loadData() {
        if (!dataFile.exists()) {
            return;
        }
        try (Reader reader = new FileReader(dataFile)) {
            Type listType = new TypeToken<List<UserDetail>>() {}.getType();
            List<UserDetail> userList = gson.fromJson(reader, listType);

            if (userList != null) {
                for (UserDetail profile : userList) {
                    userProfiles.put(profile.getUserId(), profile);
                }
            }
            log.info("Successfully loaded data for {} users.", userProfiles.size());

            rebuildFavoriteIndex();

        } catch (IOException e) {
            log.error("Failed to load user data!", e);
        }
    }

    private void rebuildFavoriteIndex() {
        log.info("Rebuilding favorite index...");
        favoriteIndex.clear();
        for (UserDetail profile : userProfiles.values()) {
            for (long favoriteId : profile.getFavorites()) {
                favoriteIndex.computeIfAbsent(favoriteId, k -> new CopyOnWriteArrayList<>()).add(profile.getUserId());
            }
        }
        log.info("Favorite index rebuilt successfully.");
    }
}
