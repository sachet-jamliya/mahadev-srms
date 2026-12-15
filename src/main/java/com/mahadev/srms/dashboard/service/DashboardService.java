package com.mahadev.srms.dashboard.service;

import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.customer.entity.CustomerActivity;
import com.mahadev.srms.customer.entity.CustomerStatus;
import com.mahadev.srms.customer.entity.DocumentType;
import com.mahadev.srms.dashboard.dto.DashboardRange;
import com.mahadev.srms.dashboard.dto.DashboardResponse;
import com.mahadev.srms.dashboard.dto.DashboardResponse.Attention;
import com.mahadev.srms.dashboard.dto.DashboardResponse.AttentionItem;
import com.mahadev.srms.dashboard.dto.DashboardResponse.AttentionList;
import com.mahadev.srms.dashboard.dto.DashboardResponse.Kpis;
import com.mahadev.srms.dashboard.dto.DashboardResponse.ModelSales;
import com.mahadev.srms.dashboard.dto.DashboardResponse.MonthSales;
import com.mahadev.srms.dashboard.dto.DashboardResponse.Period;
import com.mahadev.srms.dashboard.dto.DashboardResponse.RecentActivity;
import com.mahadev.srms.dashboard.dto.DashboardResponse.JobItem;
import com.mahadev.srms.dashboard.dto.DashboardResponse.Workshop;
import com.mahadev.srms.invoice.entity.InvoiceStatus;
import com.mahadev.srms.workshop.config.WorkshopProperties;
import com.mahadev.srms.workshop.entity.ServiceJob;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import com.mahadev.srms.vehicle.entity.VehicleStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Read-only figures for the dashboard home page. Sales figures count issued invoices only (cancelled ones are
 * ignored) by invoice date; "today" is the showroom's date in India.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    static final ZoneId SHOWROOM_TIME = ZoneId.of("Asia/Kolkata");
    /** How far ahead (and, for insurance, back) the "needs attention" lists look. */
    static final int ATTENTION_DAYS = 30;
    /** Scooters bought this long ago or less without an issued invoice are flagged; older ones predate the app. */
    static final int NOT_INVOICED_DAYS = 90;
    static final int ATTENTION_ITEMS = 10;
    static final int TOP_MODELS = 5;
    static final int RECENT_ACTIVITY = 8;

    private static final List<DocumentType> AADHAAR = List.of(DocumentType.AADHAAR, DocumentType.AADHAAR_FRONT);
    private static final List<DocumentType> PAN = List.of(DocumentType.PAN, DocumentType.PAN_FRONT);

    private final EntityManager em;
    private final WorkshopProperties workshopProperties;
    private final Clock clock = Clock.system(SHOWROOM_TIME);

    public DashboardResponse dashboard(DashboardRange range) {
        long started = System.nanoTime();
        LocalDate today = LocalDate.now(clock);
        Period period = period(range, today);
        Period previous = previousPeriod(range, today);
        LocalDate fyStart = financialYearStart(today);
        log.debug("Building dashboard for {}: {} to {} (previous {} to {})", range, period.from(), period.to(),
                previous.from(), previous.to());

        DashboardResponse response = new DashboardResponse(
                today, range, period, previous,
                kpis(period, previous),
                attention(today),
                "%d-%02d".formatted(fyStart.getYear(), (fyStart.getYear() + 1) % 100),
                monthlySales(fyStart),
                topModels(fyStart, today),
                recentActivity(),
                workshop(today, period, previous));
        log.debug("Dashboard for {} built in {} ms", range, (System.nanoTime() - started) / 1_000_000);
        return response;
    }

    // ---- periods -------------------------------------------------------------------------------------------

    static Period period(DashboardRange range, LocalDate today) {
        return switch (range) {
            case THIS_MONTH -> new Period(today.withDayOfMonth(1), today);
            case LAST_MONTH -> wholeMonth(YearMonth.from(today).minusMonths(1));
            case THIS_FY -> new Period(financialYearStart(today), today);
        };
    }

    static Period previousPeriod(DashboardRange range, LocalDate today) {
        return switch (range) {
            case THIS_MONTH -> wholeMonth(YearMonth.from(today).minusMonths(1));
            case LAST_MONTH -> wholeMonth(YearMonth.from(today).minusMonths(2));
            case THIS_FY -> {
                LocalDate start = financialYearStart(today).minusYears(1);
                yield new Period(start, start.plusYears(1).minusDays(1));
            }
        };
    }

    /** Indian financial year: 1 April to 31 March. */
    static LocalDate financialYearStart(LocalDate date) {
        int year = date.getMonthValue() >= 4 ? date.getYear() : date.getYear() - 1;
        return LocalDate.of(year, 4, 1);
    }

    private static Period wholeMonth(YearMonth month) {
        return new Period(month.atDay(1), month.atEndOfMonth());
    }

    // ---- figures -------------------------------------------------------------------------------------------

    private Kpis kpis(Period period, Period previous) {
        Object[] now = sales(period);
        Object[] before = sales(previous);
        long onRoad = em.createQuery("""
                        select count(v) from CustomerVehicle v
                        where v.status = :active and (v.soldBy is null or v.soldBy <> :outside)""", Long.class)
                .setParameter("active", VehicleStatus.ACTIVE)
                .setParameter("outside", CustomerVehicle.SoldBy.OUTSIDE)
                .getSingleResult();
        return new Kpis((Long) now[0], (Long) before[0], (BigDecimal) now[1], (BigDecimal) before[1],
                newCustomers(period), newCustomers(previous), onRoad);
    }

    /** [number of issued invoices, their total value]. */
    private Object[] sales(Period p) {
        return em.createQuery("""
                        select count(i), coalesce(sum(i.grandTotal), 0) from Invoice i
                        where i.status = :issued and i.invoiceDate between :from and :to""", Object[].class)
                .setParameter("issued", InvoiceStatus.ISSUED)
                .setParameter("from", p.from())
                .setParameter("to", p.to())
                .getSingleResult();
    }

    private long newCustomers(Period p) {
        return em.createQuery("select count(c) from Customer c where c.createdAt >= :from and c.createdAt < :to", Long.class)
                .setParameter("from", startOf(p.from()))
                .setParameter("to", startOf(p.to().plusDays(1)))
                .getSingleResult();
    }

    private List<MonthSales> monthlySales(LocalDate fyStart) {
        List<Object[]> rows = em.createQuery("""
                        select extract(year from i.invoiceDate), extract(month from i.invoiceDate), count(i), coalesce(sum(i.grandTotal), 0)
                        from Invoice i
                        where i.status = :issued and i.invoiceDate between :from and :to
                        group by extract(year from i.invoiceDate), extract(month from i.invoiceDate)""", Object[].class)
                .setParameter("issued", InvoiceStatus.ISSUED)
                .setParameter("from", fyStart)
                .setParameter("to", fyStart.plusYears(1).minusDays(1))
                .getResultList();
        Map<YearMonth, Object[]> byMonth = new HashMap<>();
        for (Object[] row : rows) {
            byMonth.put(YearMonth.of(((Number) row[0]).intValue(), ((Number) row[1]).intValue()), row);
        }
        List<MonthSales> months = new ArrayList<>(12);
        for (int i = 0; i < 12; i++) {
            YearMonth month = YearMonth.from(fyStart).plusMonths(i);
            Object[] row = byMonth.get(month);
            months.add(row == null
                    ? new MonthSales(month.toString(), 0, BigDecimal.ZERO)
                    : new MonthSales(month.toString(), ((Number) row[2]).longValue(), (BigDecimal) row[3]));
        }
        return months;
    }

    private List<ModelSales> topModels(LocalDate from, LocalDate to) {
        return em.createQuery("""
                        select i.modelName, count(i) from Invoice i
                        where i.status = :issued and i.invoiceDate between :from and :to
                        group by i.modelName order by count(i) desc, i.modelName""", Object[].class)
                .setParameter("issued", InvoiceStatus.ISSUED)
                .setParameter("from", from)
                .setParameter("to", to)
                .setMaxResults(TOP_MODELS)
                .getResultList().stream()
                .map(row -> new ModelSales((String) row[0], ((Number) row[1]).longValue()))
                .toList();
    }

    private List<RecentActivity> recentActivity() {
        return em.createQuery("""
                        select a from CustomerActivity a join fetch a.customer
                        order by a.occurredAt desc, a.id desc""", CustomerActivity.class)
                .setMaxResults(RECENT_ACTIVITY)
                .getResultList().stream()
                .map(a -> new RecentActivity(a.getCustomer().getId(), a.getCustomer().getCustomerCode(),
                        a.getCustomer().getFullName(), a.getActivityType().name(), a.getDescription(), a.getOccurredAt()))
                .toList();
    }

    // ---- workshop ------------------------------------------------------------------------------------------

    private static final EnumSet<ServiceJob.Status> IN_WORKSHOP =
            EnumSet.of(ServiceJob.Status.OPEN, ServiceJob.Status.IN_PROGRESS, ServiceJob.Status.READY);
    private static final EnumSet<ServiceJob.Status> WORKING = EnumSet.of(ServiceJob.Status.OPEN, ServiceJob.Status.IN_PROGRESS);
    /** Jobs still being worked on after the day they were promised back (ready jobs only wait for the customer). */
    private static final String OVERDUE_WHERE = " where j.status in :working and j.promisedDate < :today";
    /** A free service that became due this long ago is still worth a reminder call. */
    static final int FREE_SERVICE_OVERDUE_DAYS = 60;

    private Workshop workshop(LocalDate today, Period period, Period previous) {
        Map<ServiceJob.Status, Long> byStatus = new HashMap<>();
        for (Object[] row : em.createQuery("select j.status, count(j) from ServiceJob j where j.status in :active group by j.status",
                        Object[].class)
                .setParameter("active", IN_WORKSHOP).getResultList()) {
            byStatus.put((ServiceJob.Status) row[0], (Long) row[1]);
        }

        long overdueCount = em.createQuery("select count(j) from ServiceJob j" + OVERDUE_WHERE, Long.class)
                .setParameter("working", WORKING).setParameter("today", today).getSingleResult();
        List<JobItem> overdue = overdueCount == 0 ? List.of() : em.createQuery(
                        "select j from ServiceJob j join fetch j.customer join fetch j.vehicle" + OVERDUE_WHERE
                                + " order by j.promisedDate, j.id", ServiceJob.class)
                .setParameter("working", WORKING).setParameter("today", today)
                .setMaxResults(ATTENTION_ITEMS)
                .getResultList().stream().map(DashboardService::jobItem).toList();

        Object[] now = delivered(period);
        Object[] before = delivered(previous);
        log.debug("Workshop: in workshop by status {}, overdue jobs {}, delivered {} (previous {})", byStatus, overdueCount,
                now[0], before[0]);
        return new Workshop(byStatus.getOrDefault(ServiceJob.Status.OPEN, 0L),
                byStatus.getOrDefault(ServiceJob.Status.IN_PROGRESS, 0L),
                byStatus.getOrDefault(ServiceJob.Status.READY, 0L),
                overdueCount, overdue,
                (Long) now[0], (Long) before[0], (BigDecimal) now[1], (BigDecimal) before[1],
                freeServicesDue(today));
    }

    /** [jobs delivered in the period, labour + parts of those jobs (no GST)]. */
    private Object[] delivered(Period p) {
        Object[] labour = em.createQuery("select count(j), coalesce(sum(j.labourCharge), 0) from ServiceJob j"
                        + " where j.status = :delivered and j.deliveredAt >= :from and j.deliveredAt < :to", Object[].class)
                .setParameter("delivered", ServiceJob.Status.DELIVERED)
                .setParameter("from", startOf(p.from()))
                .setParameter("to", startOf(p.to().plusDays(1)))
                .getSingleResult();
        BigDecimal parts = em.createQuery("select coalesce(sum(p.amount), 0) from ServiceJobPart p"
                        + " where p.job.status = :delivered and p.job.deliveredAt >= :from and p.job.deliveredAt < :to", BigDecimal.class)
                .setParameter("delivered", ServiceJob.Status.DELIVERED)
                .setParameter("from", startOf(p.from()))
                .setParameter("to", startOf(p.to().plusDays(1)))
                .getSingleResult();
        return new Object[]{labour[0], ((BigDecimal) labour[1]).add(parts)};
    }

    /**
     * Scooters sold by Mahadev EV whose next unused free service is due within the next 30 days or became due in the
     * last 60. Scooters already in the workshop are left out.
     */
    private AttentionList freeServicesDue(LocalDate today) {
        List<Integer> months = workshopProperties.freeServiceMonths();
        if (months.isEmpty()) {
            log.debug("No free services configured; skipping free services due");
            return new AttentionList(0, List.of());
        }
        LocalDate dueUntil = today.plusDays(ATTENTION_DAYS);
        LocalDate dueSince = today.minusDays(FREE_SERVICE_OVERDUE_DAYS);
        int maxMonths = months.stream().max(Integer::compare).orElse(0);
        // Only scooters young enough to still have a free service due in that window.
        List<CustomerVehicle> scooters = em.createQuery("select v from CustomerVehicle v join fetch v.customer"
                        + " where v.status = :active and (v.soldBy is null or v.soldBy <> :outside)"
                        + " and v.purchaseDate >= :boughtSince", CustomerVehicle.class)
                .setParameter("active", VehicleStatus.ACTIVE)
                .setParameter("outside", CustomerVehicle.SoldBy.OUTSIDE)
                .setParameter("boughtSince", dueSince.minusMonths(maxMonths))
                .getResultList();
        if (scooters.isEmpty()) {
            log.debug("No scooters young enough for a free service between {} and {}", dueSince, dueUntil);
            return new AttentionList(0, List.of());
        }

        Map<Long, Set<Integer>> used = new HashMap<>();
        Set<Long> inWorkshop = new HashSet<>();
        for (Object[] row : em.createQuery("select j.vehicle.id, j.freeServiceNumber, j.status from ServiceJob j"
                        + " where j.vehicle.id in :ids and j.status <> :cancelled", Object[].class)
                .setParameter("ids", scooters.stream().map(CustomerVehicle::getId).toList())
                .setParameter("cancelled", ServiceJob.Status.CANCELLED)
                .getResultList()) {
            Long vehicleId = (Long) row[0];
            if (row[1] != null) used.computeIfAbsent(vehicleId, k -> new HashSet<>()).add((Integer) row[1]);
            if (IN_WORKSHOP.contains((ServiceJob.Status) row[2])) inWorkshop.add(vehicleId);
        }

        List<AttentionItem> due = new ArrayList<>();
        for (CustomerVehicle v : scooters) {
            if (inWorkshop.contains(v.getId())) continue;
            Set<Integer> taken = used.getOrDefault(v.getId(), Set.of());
            for (int i = 0; i < months.size(); i++) {
                if (taken.contains(i + 1)) continue;
                // Only the next unused free service counts.
                LocalDate dueDate = v.getPurchaseDate().plusMonths(months.get(i));
                if (!dueDate.isBefore(dueSince) && !dueDate.isAfter(dueUntil)) {
                    due.add(item(v, dueDate, "Free service " + (i + 1)));
                }
                break;
            }
        }
        due.sort(Comparator.comparing(AttentionItem::date).thenComparing(AttentionItem::vehicleId));
        log.debug("Free services due between {} and {}: {} of {} scooters checked ({} in the workshop)", dueSince, dueUntil,
                due.size(), scooters.size(), inWorkshop.size());
        return new AttentionList(due.size(), due.stream().limit(ATTENTION_ITEMS).toList());
    }

    private static JobItem jobItem(ServiceJob j) {
        Customer c = j.getCustomer();
        CustomerVehicle v = j.getVehicle();
        String number = v.getRegistrationNumber() != null ? v.getRegistrationNumber() : v.getChassisNumber();
        return new JobItem(j.getId(), j.getJobNumber(), j.getStatus().name(), c.getId(), c.getFullName(), c.getPrimaryMobile(),
                v.getId(), v.getModelName() + " · " + number, j.getPromisedDate());
    }

    // ---- needs attention -----------------------------------------------------------------------------------

    private Attention attention(LocalDate today) {
        LocalDate until = today.plusDays(ATTENTION_DAYS);
        AttentionList insurance = insuranceExpiring(today.minusDays(ATTENTION_DAYS), until);
        AttentionList warranty = warrantyEnding(today, until);
        AttentionList kyc = missingKyc();
        AttentionList notInvoiced = notInvoiced(today.minusDays(NOT_INVOICED_DAYS));
        log.debug("Needs attention: insurance {}, warranty {}, missing KYC {}, not invoiced {}", insurance.count(),
                warranty.count(), kyc.count(), notInvoiced.count());
        return new Attention(ATTENTION_DAYS, insurance, warranty, kyc, notInvoiced);
    }

    /** Policies that expired in the last 30 days or expire in the next 30: both need a renewal call. */
    private AttentionList insuranceExpiring(LocalDate from, LocalDate to) {
        String where = """
                from CustomerVehicle v where v.status = :active
                and v.insuranceValidUntil between :from and :to""";
        return vehicleList(where, "v.insuranceValidUntil", params(from, to),
                v -> item(v, v.getInsuranceValidUntil(), "Insurance"));
    }

    private AttentionList warrantyEnding(LocalDate from, LocalDate to) {
        String where = """
                from CustomerVehicle v where v.status = :active
                and (v.vehicleWarrantyUntil between :from and :to or v.batteryWarrantyUntil between :from and :to)""";
        return vehicleList(where, "least(coalesce(v.vehicleWarrantyUntil, v.batteryWarrantyUntil), coalesce(v.batteryWarrantyUntil, v.vehicleWarrantyUntil))",
                params(from, to), v -> {
                    boolean vehicle = within(v.getVehicleWarrantyUntil(), from, to);
                    boolean battery = within(v.getBatteryWarrantyUntil(), from, to);
                    String detail = vehicle && battery ? "Vehicle and battery warranty"
                            : vehicle ? "Vehicle warranty" : "Battery warranty";
                    LocalDate date = vehicle && battery
                            ? min(v.getVehicleWarrantyUntil(), v.getBatteryWarrantyUntil())
                            : vehicle ? v.getVehicleWarrantyUntil() : v.getBatteryWarrantyUntil();
                    return item(v, date, detail);
                });
    }

    /** Active scooters bought recently that have no issued invoice yet. */
    private AttentionList notInvoiced(LocalDate boughtSince) {
        String where = """
                from CustomerVehicle v where v.status = :active and v.purchaseDate >= :since
                and (v.soldBy is null or v.soldBy <> :outside)
                and not exists (select 1 from Invoice i where i.vehicle = v and i.status = :issued)""";
        Map<String, Object> params = Map.of("since", boughtSince, "issued", InvoiceStatus.ISSUED,
                "outside", CustomerVehicle.SoldBy.OUTSIDE);
        return vehicleList(where, "v.purchaseDate", params, v -> item(v, v.getPurchaseDate(), "Bought"));
    }

    /** Active customers without an Aadhaar or a PAN photo. */
    private AttentionList missingKyc() {
        String where = """
                from Customer c where c.status = :active and (
                  not exists (select 1 from CustomerDocument d where d.customer = c and d.documentType in :aadhaar)
                  or not exists (select 1 from CustomerDocument d where d.customer = c and d.documentType in :pan))""";
        long count = em.createQuery("select count(c) " + where, Long.class)
                .setParameter("active", CustomerStatus.ACTIVE)
                .setParameter("aadhaar", AADHAAR)
                .setParameter("pan", PAN)
                .getSingleResult();
        if (count == 0) return new AttentionList(0, List.of());

        List<Customer> customers = em.createQuery("select c " + where + " order by c.createdAt desc, c.id desc", Customer.class)
                .setParameter("active", CustomerStatus.ACTIVE)
                .setParameter("aadhaar", AADHAAR)
                .setParameter("pan", PAN)
                .setMaxResults(ATTENTION_ITEMS)
                .getResultList();
        List<Long> ids = customers.stream().map(Customer::getId).toList();
        Map<Long, List<DocumentType>> held = new HashMap<>();
        for (Object[] row : em.createQuery("""
                        select d.customer.id, d.documentType from CustomerDocument d
                        where d.customer.id in :ids and d.documentType in :types""", Object[].class)
                .setParameter("ids", ids)
                .setParameter("types", List.of(DocumentType.AADHAAR, DocumentType.AADHAAR_FRONT, DocumentType.PAN, DocumentType.PAN_FRONT))
                .getResultList()) {
            held.computeIfAbsent((Long) row[0], k -> new ArrayList<>()).add((DocumentType) row[1]);
        }
        List<AttentionItem> items = customers.stream().map(c -> {
            List<DocumentType> docs = held.getOrDefault(c.getId(), List.of());
            boolean aadhaar = docs.stream().anyMatch(AADHAAR::contains);
            boolean pan = docs.stream().anyMatch(PAN::contains);
            String detail = !aadhaar && !pan ? "Aadhaar and PAN missing" : !aadhaar ? "Aadhaar missing" : "PAN missing";
            return new AttentionItem(c.getId(), c.getCustomerCode(), c.getFullName(), c.getPrimaryMobile(),
                    null, null, null, detail);
        }).toList();
        return new AttentionList(count, items);
    }

    private AttentionList vehicleList(String where, String orderBy, Map<String, Object> params,
                                      Function<CustomerVehicle, AttentionItem> toItem) {
        TypedQuery<Long> countQuery = em.createQuery("select count(v) " + where, Long.class)
                .setParameter("active", VehicleStatus.ACTIVE);
        params.forEach(countQuery::setParameter);
        long count = countQuery.getSingleResult();
        if (count == 0) return new AttentionList(0, List.of());

        TypedQuery<CustomerVehicle> listQuery = em.createQuery(
                        "select v " + where.replaceFirst("from CustomerVehicle v", "from CustomerVehicle v join fetch v.customer")
                                + " order by " + orderBy + ", v.id", CustomerVehicle.class)
                .setParameter("active", VehicleStatus.ACTIVE)
                .setMaxResults(ATTENTION_ITEMS);
        params.forEach(listQuery::setParameter);
        return new AttentionList(count, listQuery.getResultList().stream().map(toItem).toList());
    }

    private static AttentionItem item(CustomerVehicle v, LocalDate date, String detail) {
        Customer c = v.getCustomer();
        String number = v.getRegistrationNumber() != null ? v.getRegistrationNumber() : v.getChassisNumber();
        return new AttentionItem(c.getId(), c.getCustomerCode(), c.getFullName(), c.getPrimaryMobile(),
                v.getId(), v.getModelName() + " · " + number, date, detail);
    }

    private static Map<String, Object> params(LocalDate from, LocalDate to) {
        return Map.of("from", from, "to", to);
    }

    private static boolean within(LocalDate date, LocalDate from, LocalDate to) {
        return date != null && !date.isBefore(from) && !date.isAfter(to);
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }

    private static Instant startOf(LocalDate date) {
        return date.atStartOfDay(SHOWROOM_TIME).toInstant();
    }
}
