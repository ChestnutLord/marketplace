package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.category.Category;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static com.dimidev.marketplace.util.DataUtils.newChildCategory;
import static com.dimidev.marketplace.util.DataUtils.newRootCategory;
import static org.assertj.core.api.Assertions.assertThat;

class CategoryRepositoryTest extends AbstractRepositoryIntegrationTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Test save category functionality")
    void givenCategoryObject_whenSave_thenCategoryIsCreated() {
        //given
        Category category = newRootCategory("Electronics");

        //when
        Category saved = categoryRepository.save(category);

        //then
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Electronics");
    }

    @Test
    @DisplayName("findByParentIsNull returns only root categories")
    void givenParentAndChildCategories_whenFindByParentIsNull_thenReturnsOnlyRoots() {
        //given
        Category root = categoryRepository.save(newRootCategory("Root"));
        categoryRepository.save(newChildCategory("Child", root));

        //when
        var roots = categoryRepository.findByParentIsNull();

        //then
        assertThat(roots).hasSize(1);
        assertThat(roots.getFirst().getName()).isEqualTo("Root");
    }

    @Test
    @DisplayName("findByParentId returns direct children of parent")
    void givenParentCategory_whenFindByParentId_thenReturnsChildren() {
        //given
        Category root = categoryRepository.save(newRootCategory("Clothing"));
        categoryRepository.save(newChildCategory("Shoes", root));
        categoryRepository.save(newChildCategory("Jackets", root));

        //when
        var children = categoryRepository.findByParentId(root.getId());

        //then
        assertThat(children).extracting(Category::getName).containsExactlyInAnyOrder("Shoes", "Jackets");
    }

    @Test
    @DisplayName("Delete removes category when it has no dependent rows")
    void givenSavedRootCategory_whenDeleteById_thenCategoryIsRemoved() {
        //given
        Category saved = categoryRepository.save(newRootCategory("ToDelete"));

        //when
        categoryRepository.deleteById(saved.getId());

        //then
        assertThat(categoryRepository.findById(saved.getId())).isEmpty();
    }

    @Test
    @DisplayName("DB FK: deleting parent row cascades to child rows (ON DELETE CASCADE)")
    void givenParentWithChildren_whenSqlDeleteParentRow_thenChildrenRemovedByFkCascade() {
        //given
        Category parent = categoryRepository.save(newRootCategory("ParentCascade"));
        Category childA = categoryRepository.save(newChildCategory("ChildA", parent));
        Category childB = categoryRepository.save(newChildCategory("ChildB", parent));

        //when
        jdbcTemplate.update("DELETE FROM categories WHERE id = ?", parent.getId());

        //then
        Long remaining = jdbcTemplate.queryForObject(
                "select count(*) from categories where id in (?, ?, ?)",
                Long.class,
                parent.getId(),
                childA.getId(),
                childB.getId());
        assertThat(remaining).isZero();
    }
}
