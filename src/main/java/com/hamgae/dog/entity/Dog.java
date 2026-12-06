package com.hamgae.dog.entity;

import com.hamgae.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 회원:반려견 = 1:1 (member_id UQ)
 * (id, member_id) UQ는 walk_sessions의 (dog_id, member_id) 복합 FK가 참조합니다.
 * 엔티티 간 연관관계는 ID로만 참조합니다.
 */
@Getter
@Entity
@Table(
        name = "dogs",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_dogs_member_id", columnNames = "member_id"),
                @UniqueConstraint(name = "uq_dogs_id_member_id", columnNames = {"id", "member_id"})
        }
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Dog extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    // 명세: 이름 글자 수 제한 없음, 특수문자 허용
    @Column(nullable = false, columnDefinition = "TEXT")
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DogSize size;

    private Dog(Long memberId, String name, DogSize size) {
        this.memberId = memberId;
        this.name = name;
        this.size = size;
    }

    public static Dog create(Long memberId, String name, DogSize size) {
        return new Dog(memberId, name, size);
    }

    public void update(String name, DogSize size) {
        this.name = name;
        this.size = size;
    }
}
