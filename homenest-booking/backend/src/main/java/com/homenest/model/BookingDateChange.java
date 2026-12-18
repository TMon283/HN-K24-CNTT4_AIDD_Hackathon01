package com.homenest.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/** One successful check-in date change of a booking (table created by Hibernate ddl-auto=update). */
@Entity
@Table(name = "booking_date_changes")
public class BookingDateChange {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "booking_id", nullable = false, foreignKey = @ForeignKey(name = "fk_date_changes_booking"))
  private Booking booking;

  @Column(name = "old_check_in_date", nullable = false)
  private LocalDate oldCheckInDate;

  @Column(name = "new_check_in_date", nullable = false)
  private LocalDate newCheckInDate;

  @Column(name = "notice_days", nullable = false)
  private int noticeDays;

  @Column(nullable = false)
  private int fee;

  @Column(name = "changed_date", nullable = false)
  private LocalDate changedDate;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public Booking getBooking() { return booking; }
  public void setBooking(Booking booking) { this.booking = booking; }

  public LocalDate getOldCheckInDate() { return oldCheckInDate; }
  public void setOldCheckInDate(LocalDate oldCheckInDate) { this.oldCheckInDate = oldCheckInDate; }

  public LocalDate getNewCheckInDate() { return newCheckInDate; }
  public void setNewCheckInDate(LocalDate newCheckInDate) { this.newCheckInDate = newCheckInDate; }

  public int getNoticeDays() { return noticeDays; }
  public void setNoticeDays(int noticeDays) { this.noticeDays = noticeDays; }

  public int getFee() { return fee; }
  public void setFee(int fee) { this.fee = fee; }

  public LocalDate getChangedDate() { return changedDate; }
  public void setChangedDate(LocalDate changedDate) { this.changedDate = changedDate; }
}
