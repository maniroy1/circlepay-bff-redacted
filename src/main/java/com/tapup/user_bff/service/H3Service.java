package com.tapup.user_bff.service;

import com.tapup.user_bff.dto.caas.H3RetailerGroupDto;
import com.tapup.user_bff.model.caas.CollectionRetailerDetail;
import com.tapup.user_bff.model.caas.VerifiedZone;
import com.tapup.user_bff.repository.CollectionRetailerDetailRepository;
import com.tapup.user_bff.repository.VerifiedZoneRepository;
import com.uber.h3core.H3Core;
import com.uber.h3core.util.LatLng;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class H3Service {

    private static final int H3_RESOLUTION = 7;

    private final H3Core h3Core;
    private final VerifiedZoneRepository verifiedZoneRepository;
    private final CollectionRetailerDetailRepository collectionRetailerDetailRepository;

    @Autowired
    public H3Service(VerifiedZoneRepository verifiedZoneRepository,
                     CollectionRetailerDetailRepository collectionRetailerDetailRepository) throws IOException {
        this.h3Core = H3Core.newInstance();
        this.verifiedZoneRepository = verifiedZoneRepository;
        this.collectionRetailerDetailRepository = collectionRetailerDetailRepository;
    }

    /**
     * Convert latitude/longitude to H3 cell ID
     */
    public String latLngToH3CellId(Double lat, Double lng) {
        if (lat == null || lng == null) {
            return null;
        }
        try {
            return h3Core.latLngToCellAddress(lat, lng, H3_RESOLUTION);
        } catch (Exception e) {
            log.error("Error converting lat/lng to H3 cell: lat={}, lng={}, error={}", lat, lng, e.getMessage());
            return null;
        }
    }

    /**
     * Convert latitude/longitude strings to H3 cell ID
     */
    public String latLngToH3CellId(String latStr, String lngStr) {
        Double lat = parseCoordinate(latStr);
        Double lng = parseCoordinate(lngStr);
        return latLngToH3CellId(lat, lng);
    }

    /**
     * Get neighboring H3 cells (ring of 1)
     */
    public List<String> getNeighborCells(String h3CellId) {
        if (h3CellId == null) {
            return List.of();
        }
        try {
            return h3Core.gridDisk(h3CellId, 1);
        } catch (Exception e) {
            log.error("Error getting neighbor cells for {}: {}", h3CellId, e.getMessage());
            return List.of();
        }
    }

    /**
     * Get centroid of an H3 cell
     */
    public LatLng getCellCentroid(String h3CellId) {
        if (h3CellId == null) {
            return null;
        }
        try {
            return h3Core.cellToLatLng(h3CellId);
        } catch (Exception e) {
            log.error("Error getting centroid for {}: {}", h3CellId, e.getMessage());
            return null;
        }
    }

    /**
     * Update or create verified zone for a cell and increment count
     */
    public VerifiedZone updateVerifiedZone(String h3CellId) {
        if (h3CellId == null) {
            return null;
        }

        Optional<VerifiedZone> existingZone = verifiedZoneRepository.findByH3CellId(h3CellId);

        VerifiedZone zone;
        if (existingZone.isPresent()) {
            zone = existingZone.get();
            zone.setVerifiedRetailerCount(zone.getVerifiedRetailerCount() + 1);
            zone.setLastVerifiedAt(new Date());
        } else {
            LatLng centroid = getCellCentroid(h3CellId);
            zone = VerifiedZone.builder()
                    .h3CellId(h3CellId)
                    .resolution(H3_RESOLUTION)
                    .verifiedRetailerCount(1)
                    .lastVerifiedAt(new Date())
                    .centroidLat(centroid != null ? centroid.lat : null)
                    .centroidLng(centroid != null ? centroid.lng : null)
                    .build();
        }

        return verifiedZoneRepository.save(zone);
    }

    /**
     * Calculate coordinate confidence based on H3 cell verification status
     * HIGH: Cell has 5+ verified retailers
     * MEDIUM: Cell has 1-4 verified, or neighbors have 3+ verified
     * LOW: No verified retailers in cell or neighbors
     */
    public String calculateConfidence(String h3CellId) {
        if (h3CellId == null) {
            return "LOW";
        }

        // Check current cell
        Optional<VerifiedZone> currentZone = verifiedZoneRepository.findByH3CellId(h3CellId);
        if (currentZone.isPresent() && currentZone.get().getVerifiedRetailerCount() >= 5) {
            return "HIGH";
        }
        if (currentZone.isPresent() && currentZone.get().getVerifiedRetailerCount() >= 3) {
            return "MEDIUM";
        }

        // Check neighbors
        List<String> neighbors = getNeighborCells(h3CellId);
        if (!neighbors.isEmpty()) {
            Integer neighborCount = verifiedZoneRepository.sumVerifiedCountByCellIds(neighbors);
            if (neighborCount != null && neighborCount >= 5) {
                return "MEDIUM";
            }
        }

        return "LOW";
    }

    /**
     * Update CollectionRetailerDetail with H3 cell ID
     * Called when agent checks in or location is manually updated
     */
    public void updateRetailerH3Index(Long collectionRetailerDetailId, String latitude, String longitude, boolean isVerified) {
        log.info("Updating H3 index for retailer ID: {}, lat: {}, lng: {}, isVerified: {}",
                collectionRetailerDetailId, latitude, longitude, isVerified);

        Optional<CollectionRetailerDetail> retailerOpt = collectionRetailerDetailRepository.findById(collectionRetailerDetailId);
        if (retailerOpt.isEmpty()) {
            log.warn("CollectionRetailerDetail not found with ID: {}", collectionRetailerDetailId);
            return;
        }

        String h3CellId = latLngToH3CellId(latitude, longitude);
        if (h3CellId == null) {
            log.warn("Could not calculate H3 cell ID for retailer ID: {}", collectionRetailerDetailId);
            return;
        }

        CollectionRetailerDetail retailer = retailerOpt.get();
        retailer.setH3CellId(h3CellId);

        // If this is a verified location (from agent check-in), update the verified zone
        if (isVerified) {
            updateVerifiedZone(h3CellId);
        }

        collectionRetailerDetailRepository.save(retailer);
        log.info("Updated retailer ID: {} with H3 cell: {}", collectionRetailerDetailId, h3CellId);
    }

    /**
     * Batch update H3 index for all retailers with coordinates
     * Used after nightly reset to re-index today's retailers
     */
    public int batchUpdateAllRetailersH3Index() {
        log.info("Starting batch H3 index update for all retailers with coordinates");

        List<CollectionRetailerDetail> allRetailers = collectionRetailerDetailRepository.findAll();
        int updatedCount = 0;

        for (CollectionRetailerDetail retailer : allRetailers) {
            if (StringUtils.hasText(retailer.getLatitude()) && StringUtils.hasText(retailer.getLongitude())) {
                String h3CellId = latLngToH3CellId(retailer.getLatitude(), retailer.getLongitude());
                if (h3CellId != null) {
                    retailer.setH3CellId(h3CellId);
                    collectionRetailerDetailRepository.save(retailer);
                    updatedCount++;
                }
            }
        }

        log.info("Batch H3 index update completed. Updated {} retailers", updatedCount);
        return updatedCount;
    }

    /**
     * Batch seed verified zones from existing agent check-ins
     * One-time migration script
     */
    public int seedVerifiedZonesFromCheckins(List<CollectionRetailerDetail> verifiedRetailers) {
        log.info("Seeding verified zones from {} verified retailers", verifiedRetailers.size());

        int seededCount = 0;
        for (CollectionRetailerDetail retailer : verifiedRetailers) {
            if (StringUtils.hasText(retailer.getLatitude()) && StringUtils.hasText(retailer.getLongitude())) {
                String h3CellId = latLngToH3CellId(retailer.getLatitude(), retailer.getLongitude());
                if (h3CellId != null) {
                    updateVerifiedZone(h3CellId);
                    seededCount++;
                }
            }
        }

        log.info("Seeded {} verified zones", seededCount);
        return seededCount;
    }

    /**
     * Get retailers grouped by H3 cell for a specific lender (distributor)
     * Includes outlier identification (retailers in cells with low/no verification)
     */
    public List<H3RetailerGroupDto> getRetailerGroupsByLender(Long lenderId) {
        log.info("Getting H3 retailer groups for lenderId: {}", lenderId);

        List<CollectionRetailerDetail> retailers;
        if (lenderId != null) {
            retailers = collectionRetailerDetailRepository.findByLenderId(lenderId);
        } else {
            retailers = collectionRetailerDetailRepository.findAll();
        }

        // Group retailers by H3 cell
        Map<String, List<CollectionRetailerDetail>> retailersByCell = retailers.stream()
                .filter(r -> StringUtils.hasText(r.getH3CellId()))
                .collect(Collectors.groupingBy(CollectionRetailerDetail::getH3CellId));

        // Also collect retailers without H3 cell (no coordinates)
        List<CollectionRetailerDetail> noCoordinates = retailers.stream()
                .filter(r -> !StringUtils.hasText(r.getH3CellId()))
                .toList();

        List<H3RetailerGroupDto> groups = new ArrayList<>();

        // Process each H3 cell group
        for (Map.Entry<String, List<CollectionRetailerDetail>> entry : retailersByCell.entrySet()) {
            String cellId = entry.getKey();
            List<CollectionRetailerDetail> cellRetailers = entry.getValue();

            // Get verified zone info
            Optional<VerifiedZone> zoneOpt = verifiedZoneRepository.findByH3CellId(cellId);
            Integer verifiedCount = zoneOpt.map(VerifiedZone::getVerifiedRetailerCount).orElse(0);

            // Get centroid
            LatLng centroid = getCellCentroid(cellId);

            // Calculate confidence for the cell
            String confidence = calculateConfidence(cellId);

            // Build retailer summaries (all retailers in same cell share the cell's confidence)
            String cellConfidence = confidence;
            List<H3RetailerGroupDto.RetailerSummary> retailerSummaries = cellRetailers.stream()
                    .map(r -> H3RetailerGroupDto.RetailerSummary.builder()
                            .id(r.getId())
                            .borrowerBusinessName(r.getBorrowerBusinessName())
                            .address(r.getAddress())
                            .latitude(r.getLatitude())
                            .longitude(r.getLongitude())
                            .coordinateConfidence(cellConfidence)
                            .lenderId(r.getLenderId())
                            .lenderName(r.getLenderName())
                            .build())
                    .toList();

            H3RetailerGroupDto group = H3RetailerGroupDto.builder()
                    .h3CellId(cellId)
                    .centroidLat(centroid != null ? centroid.lat : null)
                    .centroidLng(centroid != null ? centroid.lng : null)
                    .retailerCount(cellRetailers.size())
                    .verifiedCount(verifiedCount)
                    .confidence(confidence)
                    .retailers(retailerSummaries)
                    .build();

            groups.add(group);
        }

        // Add group for retailers without coordinates
        if (!noCoordinates.isEmpty()) {
            List<H3RetailerGroupDto.RetailerSummary> noCoordSummaries = noCoordinates.stream()
                    .map(r -> H3RetailerGroupDto.RetailerSummary.builder()
                            .id(r.getId())
                            .borrowerBusinessName(r.getBorrowerBusinessName())
                            .address(r.getAddress())
                            .latitude(r.getLatitude())
                            .longitude(r.getLongitude())
                            .coordinateConfidence("NONE")
                            .lenderId(r.getLenderId())
                            .lenderName(r.getLenderName())
                            .build())
                    .toList();

            H3RetailerGroupDto noCoordGroup = H3RetailerGroupDto.builder()
                    .h3CellId("NO_COORDINATES")
                    .centroidLat(null)
                    .centroidLng(null)
                    .retailerCount(noCoordinates.size())
                    .verifiedCount(0)
                    .confidence("NONE")
                    .retailers(noCoordSummaries)
                    .build();

            groups.add(noCoordGroup);
        }

        // Sort: LOW confidence first (outliers), then MEDIUM, then HIGH
        groups.sort((a, b) -> {
            int confidenceOrder = getConfidenceOrder(a.getConfidence()) - getConfidenceOrder(b.getConfidence());
            if (confidenceOrder != 0) return confidenceOrder;
            return b.getRetailerCount() - a.getRetailerCount(); // Then by count descending
        });

        log.info("Found {} H3 groups for lenderId: {}", groups.size(), lenderId);
        return groups;
    }

    /**
     * Get only outlier retailers (LOW or NONE confidence)
     */
    public List<H3RetailerGroupDto> getOutlierRetailersByLender(Long lenderId) {
        List<H3RetailerGroupDto> allGroups = getRetailerGroupsByLender(lenderId);
        return allGroups.stream()
                .filter(g -> "LOW".equals(g.getConfidence()) || "NONE".equals(g.getConfidence()))
                .toList();
    }

    private int getConfidenceOrder(String confidence) {
        if (confidence == null) return 0;
        return switch (confidence) {
            case "NONE" -> 0;
            case "LOW" -> 1;
            case "MEDIUM" -> 2;
            case "HIGH" -> 3;
            default -> 0;
        };
    }

    /**
     * Clear all H3 data - called nightly to reset for fresh daily indexing
     * 1. Clears h3CellId from all CollectionRetailerDetail (bulk update)
     * 2. Deletes all VerifiedZone entries
     */
    @Transactional
    public Map<String, Integer> clearAllH3Data() {
        log.info("Starting nightly H3 data reset");

        // Bulk update to clear h3CellId
        int retailersClearedCount = collectionRetailerDetailRepository.clearAllH3Data();
        log.info("Cleared H3 data from {} retailers", retailersClearedCount);

        // Delete all verified zones
        long verifiedZoneCount = verifiedZoneRepository.count();
        verifiedZoneRepository.deleteAll();
        log.info("Deleted {} verified zones", verifiedZoneCount);

        log.info("Nightly H3 data reset completed");
        return Map.of(
                "retailersCleared", retailersClearedCount,
                "verifiedZonesDeleted", (int) verifiedZoneCount
        );
    }

    /**
     * Initialize H3 indexing for today's retailers (call after nightly reset)
     * Updates H3 cell IDs for all retailers that have today's collection date
     */
    public int initializeTodayRetailersH3Index(List<CollectionRetailerDetail> todayRetailers) {
        log.info("Initializing H3 index for {} today's retailers", todayRetailers.size());

        int updatedCount = 0;
        for (CollectionRetailerDetail retailer : todayRetailers) {
            if (StringUtils.hasText(retailer.getLatitude()) && StringUtils.hasText(retailer.getLongitude())) {
                String h3CellId = latLngToH3CellId(retailer.getLatitude(), retailer.getLongitude());
                if (h3CellId != null) {
                    retailer.setH3CellId(h3CellId);
                    collectionRetailerDetailRepository.save(retailer);
                    updatedCount++;
                }
            }
        }

        log.info("Initialized H3 index for {} retailers", updatedCount);
        return updatedCount;
    }

    private Double parseCoordinate(String coordinate) {
        if (coordinate == null || coordinate.trim().isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(coordinate.trim());
        } catch (NumberFormatException e) {
            log.warn("Failed to parse coordinate: {}", coordinate);
            return null;
        }
    }

}