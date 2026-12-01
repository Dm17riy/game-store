package com.ua.gamestore.repository.jpa;

import com.ua.gamestore.domain.Game;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GameJpaRepository extends JpaRepository<Game, Long> {
    List<Game> findByGenreIgnoreCase(String genre, Sort sort);

    @Query("""
            select g from Game g
            where (:genre is null or lower(g.genre) = lower(:genre))
              and (:platform is null or lower(g.platform) = lower(:platform))
            """)
    Page<Game> findPage(@Param("genre") String genre, @Param("platform") String platform, Pageable pageable);

    @Query(value = "select * from affordable_games order by price, id", nativeQuery = true)
    List<Game> findAffordable();

    @Query(value = "select game_count_by_genre(:genre)", nativeQuery = true)
    long countByGenreFunction(@Param("genre") String genre);

    @Query(value = """
            select * from games
            where search_vector @@ plainto_tsquery('simple', :query)
            order by ts_rank(search_vector, plainto_tsquery('simple', :query)) desc, id
            """, nativeQuery = true)
    List<Game> searchFullText(@Param("query") String query);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Game g where g.id = :id")
    Optional<Game> findForUpdate(@Param("id") Long id);

    @Modifying
    @Query("delete from Game g where g.id = :id")
    int deleteGame(@Param("id") Long id);
}
