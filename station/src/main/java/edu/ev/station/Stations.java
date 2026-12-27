package edu.ev.station;

import edu.ev.common.Contracts.Point;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Entity
class Outlet {
    @Id long id;
    String station, district, address, connector;
    int kw;
    @Column(precision=8, scale=2) BigDecimal rate;
    boolean online;

    protected Outlet() {}
    Outlet(long id, String name, String area, String address, String connector, int kw, String rate, boolean online) {
        this.id=id; this.station=name; this.district=area; this.address=address;
        this.connector=connector; this.kw=kw; this.rate=new BigDecimal(rate); this.online=online;
    }
    Point view() { return new Point(id,station,district,address,connector,kw,rate,online); }
}

interface Outlets extends JpaRepository<Outlet, Long> {}

@RestController
@RequestMapping("/api/stations")
public class Stations implements CommandLineRunner {
    private final Outlets points;
    Stations(Outlets points) { this.points=points; }

    @Override public void run(String... args) {
        // Fictional outlets. Each row identifies a single reservable connector.
        if (points.count() != 0) return;
        points.saveAll(List.of(
            new Outlet(101,"Moda Pier","Kadıköy","Moda Cd. 12","CCS2",150,"9.50",true),
            new Outlet(102,"Moda Pier","Kadıköy","Moda Cd. 12","Type 2",22,"6.80",true),
            new Outlet(201,"Coast Park","Üsküdar","Sahil Yolu 34","CCS2",100,"8.90",true),
            new Outlet(301,"Ortaköy Square","Beşiktaş","Mecidiye Sk. 8","Type 2",22,"6.50",true),
            new Outlet(401,"Levent Plaza","Beşiktaş","Büyükdere Cd. 63","CCS2",180,"10.20",true),
            new Outlet(501,"Karaköy Wharf","Beyoğlu","Rıhtım Cd. 21","CCS2",120,"9.20",false),
            new Outlet(601,"Bağdat Avenue","Kadıköy","Bağdat Cd. 45","Type 2",22,"6.90",true),
            new Outlet(701,"Ataköy Marina","Bakırköy","Ataköy Sahil 9","CCS2",150,"9.70",true)
        ));
    }

    @GetMapping
    public List<Point> list(@RequestParam(defaultValue="") String location,
                            @RequestParam(defaultValue="") String connector) {
        return points.findAll().stream().map(Outlet::view)
            .filter(p -> (p.station()+" "+p.district()+" "+p.address()).toLowerCase(Locale.ROOT)
                .contains(location.toLowerCase(Locale.ROOT)))
            .filter(p -> connector.isBlank() || connector.equalsIgnoreCase(p.connector()))
            .sorted(Comparator.comparingLong(Point::id)).toList();
    }

    @GetMapping("/{id}")
    public Point detail(@PathVariable long id) {
        return points.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND,"Unknown point")).view();
    }
}
