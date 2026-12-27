package edu.ev.station;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StationsTest {
    @Test void locationAndConnectorMustBothMatch() {
        var data=mock(Outlets.class);
        when(data.findAll()).thenReturn(List.of(
            new Outlet(1,"Moda","Kadıköy","Dock","CCS2",120,"9.50",true),
            new Outlet(2,"Moda","Kadıköy","Dock","Type 2",22,"6.50",true)));
        var api=new Stations(data);
        assertEquals(1,api.list("mod","ccs2").size());
        assertTrue(api.list("Levent","CCS2").isEmpty());
    }
}
