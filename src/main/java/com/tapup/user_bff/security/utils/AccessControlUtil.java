package com.tapup.user_bff.security.utils;

import com.tapup.user_bff.model.User;
import com.tapup.user_bff.security.annotation.RequireRoles;
import com.tapup.user_bff.security.security_enum.UserRole;
import com.tapup.user_bff.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.util.Arrays;

@Slf4j
@Component
public class AccessControlUtil {

    private final UserService userService;

    public AccessControlUtil(UserService userService) {
        this.userService = userService;
    }

    /**
     * Check if the user has the required role to access the endpoint
     * @param userId The user ID from session/token
     * @param handlerMethod The controller method being accessed
     * @return true if user has access, false otherwise
     */
    public boolean hasAccess(Long userId, HandlerMethod handlerMethod) {
        if (userId == null) {
            log.warn("Access denied: User ID is null");
            return false;
        }

        Method method = handlerMethod.getMethod();
        RequireRoles requireRoles = method.getAnnotation(RequireRoles.class);
        
        if (requireRoles == null) {
            // Check class-level annotation
            requireRoles = handlerMethod.getBeanType().getAnnotation(RequireRoles.class);
        }

        // If no RequireRoles annotation is present, allow access
        if (requireRoles == null) {
            log.debug("No role requirements found for method: {}", method.getName());
            return true;
        }

        // Get user from database
        User user = userService.findById(userId);
        if (user == null) {
            log.warn("Access denied: User not found with ID: {}", userId);
            return false;
        }

        UserRole userRole = user.getUserRole();
        if (userRole == null) {
            log.warn("Access denied: User {} has no role assigned", userId);
            return false;
        }

        // Check if user's role is in the required roles
        UserRole[] requiredRoles = requireRoles.value();
        boolean hasAccess = Arrays.asList(requiredRoles).contains(userRole);
        
        if (hasAccess) {
            log.info("Access granted: User {} with role {} accessing {}", 
                    userId, userRole, method.getName());
        } else {
            log.warn("Access denied: User {} with role {} tried to access {} which requires roles: {}", 
                    userId, userRole, method.getName(), Arrays.toString(requiredRoles));
        }

        return hasAccess;
    }

    /**
     * Check if user has required roles based on URI pattern matching
     * Used for endpoints without token-based authentication
     * @param requestURI The request URI
     * @param userRole The user's role
     * @return true if user has access, false otherwise
     */
    public boolean hasAccessByURI(String requestURI, UserRole userRole) {
        
        
        
        if (userRole == null) {
            log.warn("Access denied: No user role provided for URI: {}", requestURI);
            return false;
        }

        // Define URI-based access rules - each endpoint has specific role requirements
        
        // sendOtp endpoint: Allow ADMIN, APPROVER, MANAGER, VIEWER but not SALES
//        if (requestURI.contains("/businessAccess/sendOtp")) {
//            boolean hasAccess = userRole == UserRole.ADMIN || 
//                               userRole == UserRole.APPROVER || 
//                               userRole == UserRole.MANAGER || 
//                               userRole == UserRole.VIEWER;
//            
//            if (hasAccess) {
//                log.info("Access granted: Role {} accessing sendOtp endpoint", userRole);
//            } else {
//                log.warn("Access denied: Role {} tried to access sendOtp (requires ADMIN, APPROVER, MANAGER, or VIEWER)", userRole);
//            }
//            
//            return hasAccess;
//        }
        
        // verifyOtp endpoint: Allow ADMIN, APPROVER, MANAGER, VIEWER but not SALES
//        if (requestURI.contains("/businessAccess/verifyOtp")) {
//            boolean hasAccess = userRole == UserRole.ADMIN || 
//                               userRole == UserRole.APPROVER || 
//                               userRole == UserRole.MANAGER || 
//                               userRole == UserRole.VIEWER;
//            
//            if (hasAccess) {
//                log.info("Access granted: Role {} accessing verifyOtp endpoint", userRole);
//            } else {
//                log.warn("Access denied: Role {} tried to access verifyOtp (requires ADMIN, APPROVER, MANAGER, or VIEWER)", userRole);
//            }
//            
//            return hasAccess;
//        }
        
        // user-roles endpoint: Allow ADMIN, MANAGER, APPROVER, VIEWER but not SALES
        if (requestURI.contains("/businessAccess/user-roles/get")) {
            boolean hasAccess = userRole == UserRole.ADMIN || 
                               userRole == UserRole.MANAGER || 
                               userRole == UserRole.APPROVER || 
                               userRole == UserRole.VIEWER;
            
            if (hasAccess) {
                log.info("Access granted: Role {} accessing user-roles endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access user-roles (requires ADMIN, MANAGER, APPROVER, or VIEWER)", userRole);
            }
            
            return hasAccess;
        }
        
        // users endpoint: Allow ADMIN, MANAGER, APPROVER, VIEWER but not SALES
        if (requestURI.contains("/businessAccess/users/get")) {
            boolean hasAccess = userRole == UserRole.ADMIN || 
                               userRole == UserRole.MANAGER || 
                               userRole == UserRole.APPROVER || 
                               userRole == UserRole.VIEWER;
            
            if (hasAccess) {
                log.info("Access granted: Role {} accessing users endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access users (requires ADMIN, MANAGER, APPROVER, or VIEWER)", userRole);
            }
            
            return hasAccess;
        }
        
        // transactions endpoint: Allow ADMIN, MANAGER, APPROVER, VIEWER but not SALES
        if (requestURI.contains("/businessAccess/transactions/get")) {
            boolean hasAccess = userRole == UserRole.ADMIN || 
                               userRole == UserRole.MANAGER || 
                               userRole == UserRole.APPROVER || 
                               userRole == UserRole.VIEWER;
            
            if (hasAccess) {
                log.info("Access granted: Role {} accessing transactions endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access transactions (requires ADMIN, MANAGER, APPROVER, or VIEWER)", userRole);
            }
            
            return hasAccess;
        }
        
        // updateUserStatus endpoint: Allow ADMIN, MANAGER only
        if (requestURI.contains("/businessAccess/updateUserStatus")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER;
            
            if (hasAccess) {
                log.info("Access granted: Role {} accessing updateUserStatus endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access updateUserStatus (requires ADMIN or MANAGER)", userRole);
            }
            
            return hasAccess;
        }

        // addUser endpoint: Allow ADMIN, MANAGER only
        if (requestURI.contains("/businessAccess/user/add")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER;

            if (hasAccess) {
                log.info("Access granted: Role {} accessing addUser endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access addUser (requires ADMIN or MANAGER)", userRole);
            }

            return hasAccess;
        }

        // upsertUserSettings endpoint: Allow ADMIN, MANAGER only
        if (requestURI.contains("/businessAccess/settings/upsert")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER;

            if (hasAccess) {
                log.info("Access granted: Role {} accessing upsertUserSettings endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access upsertUserSettings (requires ADMIN or MANAGER)", userRole);
            }

            return hasAccess;
        }

        // removeUser endpoint: Allow ADMIN, MANAGER only
        if (requestURI.contains("/businessAccess/user/remove")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER;

            if (hasAccess) {
                log.info("Access granted: Role {} accessing removeUser endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access removeUser (requires ADMIN or MANAGER)", userRole);
            }

            return hasAccess;
        }

        // loanAction endpoint: Allow ADMIN, MANAGER only
        if (requestURI.contains("/businessAccess/loan/action")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER || userRole == UserRole.APPROVER;

            if (hasAccess) {
                log.info("Access granted: Role {} accessing loanAction endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access loanAction (requires ADMIN or MANAGER or APPROVER)", userRole);
            }

            return hasAccess;
        }

        // loanAction endpoint: Allow ADMIN, MANAGER only
        if (requestURI.contains("/transactions/download")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER
                    || userRole == UserRole.APPROVER || userRole == UserRole.VIEWER;

            if (hasAccess) {
                log.info("Access granted: Role {} accessing downloadTransactions endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access downloadTransactions (requires ADMIN or MANAGER or APPROVER or VIEWER)", userRole);
            }

            return hasAccess;
        }

        // updateRemarks endpoint: Allow ADMIN, MANAGER only
        if (requestURI.contains("/businessAccess/updateRemarks")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER;

            if (hasAccess) {
                log.info("Access granted: Role {} accessing updateRemarks endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access updateRemarks (requires ADMIN or MANAGER)", userRole);
            }

            return hasAccess;
        }

        // processCollectionExcel endpoint: Allow ADMIN, MANAGER, USER, OWNER only
        if (requestURI.contains("/businessAccess/processCollectionExcel")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER || userRole == UserRole.USER || userRole == UserRole.OWNER;

            if (hasAccess) {
                log.info("Access granted: Role {} accessing processCollectionExcel endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access processCollectionExcel (requires ADMIN or MANAGER)", userRole);
            }

            return hasAccess;
        }


        // processCollectionPdf endpoint: Allow ADMIN, MANAGER, USER, OWNER only
        if (requestURI.contains("/businessAccess/processCollectionAddresses")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER || userRole == UserRole.USER || userRole == UserRole.OWNER;

            if (hasAccess) {
                log.info("Access granted: Role {} accessing processCollectionAddresses endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access processCollectionAddresses (requires ADMIN or MANAGER)", userRole);
            }

            return hasAccess;
        }

        // processCollectionPdf endpoint: Allow ADMIN, MANAGER, USER, OWNER only
        if (requestURI.contains("/businessAccess/processCollectionPdf")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER || userRole == UserRole.USER || userRole == UserRole.OWNER;

            if (hasAccess) {
                log.info("Access granted: Role {} accessing processCollectionPdf endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access processCollectionPdf (requires ADMIN or MANAGER)", userRole);
            }

            return hasAccess;
        }



        // getRetailersWithTodayCollections endpoint: Allow ADMIN, MANAGER, USER, OWNER only
        if (requestURI.contains("/businessAccess/getRetailersWithTodayCollections")) {
            boolean hasAccess = userRole == UserRole.ADMIN || userRole == UserRole.MANAGER || userRole == UserRole.USER || userRole == UserRole.OWNER;

            if (hasAccess) {
                log.info("Access granted: Role {} accessing getRetailersWithTodayCollections endpoint", userRole);
            } else {
                log.warn("Access denied: Role {} tried to access getRetailersWithTodayCollections (requires ADMIN or MANAGER)", userRole);
            }

            return hasAccess;
        }

        // Default: deny access to any other businessAccess endpoints not explicitly defined
        if (requestURI.startsWith("/businessAccess/")) {
            log.warn("Access denied: No specific access rules defined for businessAccess endpoint: {}", requestURI);
            return false;
        }

        // For non-admin endpoints, allow access by default
        return true;
    }
}