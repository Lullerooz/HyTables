package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.server.core.permissions.provider.PermissionProvider;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class XqediiPermissionProvider implements PermissionProvider {

    @Override
    public String getName() {
        return "XqediiCore";
    }

    @Override
    public Set<String> getUserPermissions(UUID uuid) {
        if (!DataManager.getInstance().isRanksEnabled()) return Collections.emptySet();
        if (uuid == null) return Collections.emptySet();

        DataManager.UserData user = DataManager.getInstance().getUser(uuid.toString());
        if (user != null && user.permissions != null) {
            return new HashSet<>(user.permissions);
        }
        return Collections.emptySet();
    }

    @Override
    public Set<String> getGroupsForUser(UUID uuid) {
        if (!DataManager.getInstance().isRanksEnabled()) return Collections.emptySet();
        if (uuid == null) return Collections.emptySet();

        DataManager.Rank rank = DataManager.getInstance().getPlayerRank(uuid.toString());
        if (rank != null && rank.name != null) {
            return Collections.singleton(rank.name);
        }
        return Collections.singleton("default");
    }

    @Override
    public Set<String> getGroupPermissions(String groupName) {
        if (!DataManager.getInstance().isRanksEnabled()) return Collections.emptySet();
        if (groupName == null) return Collections.emptySet();
        return resolvePermissionsRecursively(groupName, new HashSet<>());
    }

    private Set<String> resolvePermissionsRecursively(String groupName, Set<String> visitedGroups) {
        if (groupName == null) return Collections.emptySet();
        if (visitedGroups.contains(groupName.toLowerCase())) {
            return Collections.emptySet();
        }
        visitedGroups.add(groupName.toLowerCase());

        DataManager.Rank rank = DataManager.getInstance().getRank(groupName);
        if (rank == null || rank.permissions == null) {
            return Collections.emptySet();
        }

        Set<String> totalPermissions = new HashSet<>();

        for (String perm : rank.permissions) {
            if (perm == null) continue;
            totalPermissions.add(perm);

            if (perm.toLowerCase().startsWith("xqediicore.allperms.")) {
                String parentGroupName = perm.substring("xqediicore.allperms.".length());
                totalPermissions.addAll(resolvePermissionsRecursively(parentGroupName, visitedGroups));
            }
        }

        return totalPermissions;
    }

    @Override
    public void addUserPermissions(UUID uuid, Set<String> permissions) {
        if (uuid == null || permissions == null) return;

        DataManager.UserData user = DataManager.getInstance().getUser(uuid.toString());
        boolean changed = false;
        for (String perm : permissions) {
            if (perm != null && !user.permissions.contains(perm)) {
                user.permissions.add(perm);
                changed = true;
            }
        }
        if (changed) {
            DataManager.getInstance().saveUser(uuid.toString());
        }
    }

    @Override
    public void removeUserPermissions(UUID uuid, Set<String> permissions) {
        if (uuid == null || permissions == null) return;
        DataManager.UserData user = DataManager.getInstance().getUser(uuid.toString());
        if (user.permissions.removeAll(permissions)) {
            DataManager.getInstance().saveUser(uuid.toString());
        }
    }

    @Override
    public void addGroupPermissions(String groupName, Set<String> permissions) {
        if (groupName == null || permissions == null) return;
        DataManager.Rank rank = DataManager.getInstance().getRank(groupName);
        if (rank != null) {
            boolean changed = false;
            for (String perm : permissions) {
                if (perm != null && !rank.permissions.contains(perm)) {
                    rank.permissions.add(perm);
                    changed = true;
                }
            }
            if (changed) {
                DataManager.getInstance().saveRanks();
            }
        }
    }

    @Override
    public void removeGroupPermissions(String groupName, Set<String> permissions) {
        if (groupName == null || permissions == null) return;
        DataManager.Rank rank = DataManager.getInstance().getRank(groupName);
        if (rank != null) {
            if (rank.permissions.removeAll(permissions)) {
                DataManager.getInstance().saveRanks();
            }
        }
    }

    @Override
    public void addUserToGroup(UUID uuid, String groupName) {
        if (uuid == null || groupName == null) return;
        DataManager.getInstance().setPlayerRank(uuid.toString(), groupName);
    }

    @Override
    public void removeUserFromGroup(UUID uuid, String groupName) {
        if (uuid == null || groupName == null) return;
        DataManager.UserData user = DataManager.getInstance().getUser(uuid.toString());
        if (user.rank.equalsIgnoreCase(groupName)) {
            user.rank = "default";
            DataManager.getInstance().saveUser(uuid.toString());
        }
    }
}