package com.e_commerce.rest.entity;

import com.e_commerce.rest.Status;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "orders", uniqueConstraints = @UniqueConstraint(
        name = "idempotency_key_user_id",
        columnNames = {"idempotency_key", "user_id"}
))
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long orderId;

    @Column(precision = 10, scale = 2)
    private BigDecimal totalPrice;
    private LocalDate timeStamp;
    @Enumerated(EnumType.STRING)
    private Status status;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderItem> items;

    private UUID idempotencyKey;

}
