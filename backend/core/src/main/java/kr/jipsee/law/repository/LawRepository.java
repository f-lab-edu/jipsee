package kr.jipsee.law.repository;

import kr.jipsee.law.entity.Law;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LawRepository extends JpaRepository<Law, String> {}
