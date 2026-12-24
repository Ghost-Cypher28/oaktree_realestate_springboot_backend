package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.domain.SiteSetting;
import com.oaktree.estate.dto.SiteSettingsDto;
import com.oaktree.estate.repository.SiteSettingRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class SettingsService {

    public static final Map<String, String> DEFAULTS = defaults();

    private final SiteSettingRepository repository;

    public SettingsService(SiteSettingRepository repository) {
        this.repository = repository;
    }

    private static Map<String, String> defaults() {
        Map<String, String> d = new LinkedHashMap<>();
        d.put("site_name", "OakTree Estates");
        d.put("tagline", "Find a home that fits your life");
        d.put("site_description", "OakTree Estates is a modern real-estate marketplace to buy, rent and list homes with trusted local agents.");
        d.put("primary_color", "#2B4DB9");
        d.put("copyright", "© 2026 OakTree Estates. All rights reserved.");
        d.put("address", "Collins Street West, Victoria 8007, Australia.");
        d.put("hotline", "+1 246-345-0695");
        d.put("email", "hello@oaktreeestate.com");
        d.put("working_hours", "Mon – Sat: 8:00 AM – 7:00 PM");
        d.put("facebook", "https://facebook.com/oaktreeestates");
        d.put("twitter", "https://x.com/oaktreeestates");
        d.put("instagram", "https://instagram.com/oaktreeestates");
        d.put("linkedin", "https://linkedin.com/company/oaktreeestates");
        d.put("youtube", "https://youtube.com/@oaktreeestates");
        d.put("about_title", "A trusted name in modern real estate");
        d.put("about_us", "OakTree Estates began with a simple idea: buying, selling or renting a home should feel calm, transparent and genuinely human. Today our network of local experts helps families and investors find the right place at the right price, backed by clear data, honest advice and a beautifully simple experience from first search to final signature.");
        d.put("about_image", "/images/about/about-01.jpg");
        d.put("map_embed", "https://www.google.com/maps?q=Newark,New+Jersey&output=embed");
        d.put("hero_eyebrow", "Trusted real estate, reimagined");
        d.put("hero_title", "Find a place that feels like home.");
        d.put("hero_subtitle", "Browse curated homes for sale and rent, connect with local experts, and close with confidence — all in one beautifully simple place.");
        d.put("hero_image", "/images/hero/hero-01.jpg");
        d.put("download_title", "Find your next home on the go");
        d.put("download_text", "Save searches, message agents and get instant alerts the moment a matching home hits the market.");
        d.put("cta_title", "Ready to list your property?");
        d.put("cta_text", "Reach thousands of qualified buyers and renters. Post your first listing in minutes and manage everything from one dashboard.");
        d.put("cta_image", "/images/cta/cta-01.jpg");
        // Email
        d.put("mail_driver", "smtp");
        d.put("mail_host", "smtp.mailtrap.io");
        d.put("mail_port", "2525");
        d.put("mail_username", "");
        d.put("mail_password", "");
        d.put("mail_encryption", "tls");
        d.put("mail_from_address", "hello@oaktreeestate.com");
        d.put("mail_from_name", "OakTree Estates");
        // Languages
        d.put("default_language", "en");
        d.put("enabled_languages", "en,vi");
        // Permalinks
        d.put("permalink_property_prefix", "properties");
        d.put("permalink_page_prefix", "pages");
        d.put("permalink_blog_prefix", "news");
        d.put("permalink_suffix", "");
        // Social login
        d.put("social_google_enabled", "false");
        d.put("social_google_client_id", "");
        d.put("social_google_client_secret", "");
        d.put("social_facebook_enabled", "false");
        d.put("social_facebook_app_id", "");
        d.put("social_facebook_app_secret", "");
        return d;
    }

    private static String groupFor(String key) {
        if (key.startsWith("mail_")) {
            return "email";
        }
        if (key.startsWith("social_")) {
            return "social";
        }
        if (key.startsWith("permalink_")) {
            return "permalink";
        }
        if (key.equals("default_language") || key.equals("enabled_languages")) {
            return "languages";
        }
        return "general";
    }

    @Transactional(readOnly = true)
    public Map<String, String> raw() {
        Map<String, String> values = new LinkedHashMap<>(DEFAULTS);
        for (SiteSetting setting : repository.findAll()) {
            if (setting.getValue() != null) {
                values.put(setting.getKey(), setting.getValue());
            }
        }
        return values;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "settings", key = "'site'")
    public SiteSettingsDto get() {
        Map<String, String> v = raw();
        return new SiteSettingsDto(
                v.get("site_name"),
                v.get("tagline"),
                v.get("site_description"),
                v.get("primary_color"),
                v.get("copyright"),
                v.get("address"),
                v.get("hotline"),
                v.get("email"),
                v.get("working_hours"),
                v.get("facebook"),
                v.get("twitter"),
                v.get("instagram"),
                v.get("linkedin"),
                v.get("youtube"),
                v.get("about_us"),
                v.get("about_title"),
                v.get("about_image"),
                v.get("map_embed"),
                v.get("hero_eyebrow"),
                v.get("hero_title"),
                v.get("hero_subtitle"),
                v.get("hero_image"),
                v.get("download_title"),
                v.get("download_text"),
                v.get("cta_title"),
                v.get("cta_text"),
                v.get("cta_image")
        );
    }

    @Transactional
    @CacheEvict(cacheNames = "settings", allEntries = true)
    public Map<String, String> update(Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            return raw();
        }
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey() == null ? "" : entry.getKey().trim().toLowerCase(Locale.ROOT);
            if (key.isEmpty()) {
                continue;
            }
            if (!DEFAULTS.containsKey(key)) {
                throw ApiException.badRequest("Unknown setting: " + key);
            }
            String value = entry.getValue() == null ? "" : entry.getValue();
            if (value.length() > 4000) {
                throw ApiException.badRequest("The value for " + key + " is too long.");
            }
            String group = groupFor(key);
            SiteSetting setting = repository.findById(key)
                    .orElseGet(() -> SiteSetting.builder().key(key).groupName(group).build());
            setting.setValue(value);
            setting.setGroupName(group);
            com.oaktree.estate.common.AuditContext.touch(setting);
            repository.save(setting);
        }
        return raw();
    }
}
