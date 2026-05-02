package com.librario.repository;

import com.librario.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByUserId(Long userId);

    @Query("SELECT m FROM Member m WHERE " +
            "(:name IS NULL OR LOWER(m.user.name) LIKE LOWER(CONCAT('%',:name,'%'))) AND " +
            "(:email IS NULL OR LOWER(m.user.email) LIKE LOWER(CONCAT('%',:email,'%')))")
    List<Member> searchMembers(@Param("name") String name,
                               @Param("email") String email);
}