package com.dimidev.marketplace.util;

import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.model.category.CategoryStatus;
import com.dimidev.marketplace.model.ad.Comment;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Image;
import com.dimidev.marketplace.model.user.Role;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.model.user.User;

import java.math.BigDecimal;

public final class DataUtils {

    private DataUtils() {
    }

    // Named personas

    public static User getJohnDoeTransient() {
        return newUser("john.doe@test.market", "kc-john-doe");
    }

    public static User getJaneRoeTransient() {
        return newUser("jane.roe@test.market", "kc-jane-roe");
    }

    // User
    public static User newUser(String email, String keycloakSub) {
        User user = new User();
        user.setKeycloakSub(keycloakSub);
        user.setEmail(email);
        user.setRole(Role.USER);
        return user;
    }

    // Category
    public static Category newRootCategory(String name) {
        Category category = new Category();
        category.setName(name);
        category.setStatus(CategoryStatus.ACTIVE);
        return category;
    }

    public static Category newChildCategory(String name, Category parent) {
        Category category = new Category();
        category.setName(name);
        category.setStatus(CategoryStatus.ACTIVE);
        category.setParent(parent);
        return category;
    }

    public static Category newCategory(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        category.setStatus(CategoryStatus.ACTIVE);
        return category;
    }

    public static Category newCategory(Long id, String name, Category parent) {
        Category category = newCategory(id, name);
        category.setParent(parent);
        return category;
    }

    // Ad
    public static Ad newAd(User author, Category category, String title, String description, BigDecimal price,
                           Condition condition, Status status) {
        Ad ad = new Ad();
        ad.setAuthor(author);
        ad.setCategory(category);
        ad.setTitle(title);
        ad.setDescription(description);
        ad.setPrice(price);
        ad.setCondition(condition);
        ad.setStatus(status);
        return ad;
    }

    // Image
    public static Image newImage(Ad ad, String fileName, int position) {
        Image image = new Image();
        image.setAd(ad);
        image.setFileName(fileName);
        image.setPosition(position);
        return image;
    }

    // Comment
    public static Comment newComment(Ad ad, User author, String text) {
        return newComment(ad, author, null, text);
    }

    public static Comment newComment(Ad ad, User author, Comment parent, String text) {
        Comment comment = new Comment();
        comment.setAd(ad);
        comment.setAuthor(author);
        comment.setParent(parent);
        comment.setText(text);
        return comment;
    }

}
