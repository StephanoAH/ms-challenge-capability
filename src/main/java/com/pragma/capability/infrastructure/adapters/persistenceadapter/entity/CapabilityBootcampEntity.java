package com.pragma.capability.infrastructure.adapters.persistenceadapter.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table(name = "capability_bootcamps")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CapabilityBootcampEntity {

    @Id
    private Long id;

    @Column("id_capability")
    private Long idCapability;

    @Column("id_bootcamp")
    private Long idBootcamp;
}
