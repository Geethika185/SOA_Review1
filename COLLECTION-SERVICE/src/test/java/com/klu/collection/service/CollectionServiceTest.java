package com.klu.collection.service;

import com.klu.collection.client.BinClient;
import com.klu.collection.client.RouteClient;
import com.klu.collection.dto.BinDto;
import com.klu.collection.entity.CollectionRecord;
import com.klu.collection.repository.CollectionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CollectionServiceTest {

    @Mock
    private CollectionRepository repository;

    @Mock
    private BinClient binClient;

    @Mock
    private RouteClient routeClient;

    private CollectionService collectionService;

    @BeforeEach
    void setUp() {
        collectionService = new CollectionService(repository, binClient, routeClient);
    }

    private BinDto bin(String code, int fillLevel) {
        BinDto bin = new BinDto();
        bin.setId(1L);
        bin.setBinCode(code);
        bin.setLocation("Main St");
        bin.setFillLevel(fillLevel);
        bin.setStatus(fillLevel >= 70 ? "FULL" : "PARTIAL");
        return bin;
    }

    @Test
    void schedulePickup_rejectsBinBelowThreshold() {
        when(binClient.getBinByCode("BIN-1")).thenReturn(bin("BIN-1", 40));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> collectionService.schedulePickup("BIN-1", "ravi", null));

        assertTrue(ex.getMessage().contains("not required yet"));
        verify(repository, never()).save(any());
    }

    @Test
    void schedulePickup_acceptsFullBin_andNotifiesRoute() {
        when(binClient.getBinByCode("BIN-1")).thenReturn(bin("BIN-1", 85));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(routeClient.updateRouteStatus(any(), any())).thenReturn(null);

        CollectionRecord record = collectionService.schedulePickup("BIN-1", "ravi", 7L);

        assertEquals("BIN-1", record.getBinCode());
        assertEquals("PENDING", record.getStatus());
        assertEquals(7L, record.getRouteId());

        ArgumentCaptor<RouteClient.RouteStatusUpdate> captor =
                ArgumentCaptor.forClass(RouteClient.RouteStatusUpdate.class);
        verify(routeClient).updateRouteStatus(eq(7L), captor.capture());
        assertEquals("SCHEDULED", captor.getValue().getStatus());
    }

    @Test
    void completePickup_resetsBin_andClosesRoute() {
        CollectionRecord pending = new CollectionRecord();
        pending.setId(5L);
        pending.setBinCode("BIN-1");
        pending.setStatus("PENDING");
        pending.setRouteId(7L);
        when(repository.findById(5L)).thenReturn(Optional.of(pending));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(binClient.markCollected("BIN-1")).thenReturn(bin("BIN-1", 0));
        when(routeClient.updateRouteStatus(any(), any())).thenReturn(null);

        CollectionRecord completed = collectionService.completePickup(5L);

        assertEquals("COMPLETED", completed.getStatus());
        verify(binClient).markCollected("BIN-1");
        verify(routeClient).updateRouteStatus(eq(7L),
                argThat(update -> "COMPLETED".equals(update.getStatus())));
    }

    @Test
    void completePickup_unknownId_throws() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> collectionService.completePickup(99L));
        verify(binClient, never()).markCollected(any());
    }
}
