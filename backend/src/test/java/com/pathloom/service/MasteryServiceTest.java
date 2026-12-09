package com.pathloom.service;

import com.pathloom.entity.UserKpMastery;
import com.pathloom.mapper.KnowledgePointMapper;
import com.pathloom.mapper.UserKpMasteryMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MasteryServiceTest {

    private UserKpMasteryMapper masteryMapper;
    private MasteryService masteryService;

    @BeforeEach
    void setUp() {
        masteryMapper = mock(UserKpMasteryMapper.class);
        masteryService = new MasteryService(masteryMapper, mock(KnowledgePointMapper.class));
    }

    private UserKpMastery row(long kpId, int mastery) {
        UserKpMastery row = new UserKpMastery();
        row.setUserId(7L);
        row.setKpId(kpId);
        row.setMastery(mastery);
        return row;
    }

    @Test
    void mapOfReturnsMasteryByKpId() {
        when(masteryMapper.selectList(any())).thenReturn(List.of(row(1L, 80), row(2L, 40)));

        Map<Long, Integer> map = masteryService.mapOf(7L);

        assertEquals(2, map.size());
        assertEquals(80, map.get(1L));
        assertEquals(40, map.get(2L));
    }

    @Test
    void getReturnsDefaultWhenNoRow() {
        when(masteryMapper.selectOne(any())).thenReturn(null);

        assertEquals(MasteryService.DEFAULT_MASTERY, masteryService.get(7L, 99L));
    }

    @Test
    void applyDeltaInsertsRowWhenMissing() {
        when(masteryMapper.selectOne(any())).thenReturn(null);

        int after = masteryService.applyDelta(7L, 3L, -7);

        assertEquals(38, after);
        ArgumentCaptor<UserKpMastery> captor = ArgumentCaptor.forClass(UserKpMastery.class);
        verify(masteryMapper).insert(captor.capture());
        assertEquals(38, captor.getValue().getMastery());
        assertEquals(3L, captor.getValue().getKpId());
    }

    @Test
    void applyDeltaClampsAtZeroAndHundred() {
        when(masteryMapper.selectOne(any())).thenReturn(row(1L, 3));
        assertEquals(0, masteryService.applyDelta(7L, 1L, -10));

        when(masteryMapper.selectOne(any())).thenReturn(row(2L, 98));
        assertEquals(100, masteryService.applyDelta(7L, 2L, 10));
    }
}
