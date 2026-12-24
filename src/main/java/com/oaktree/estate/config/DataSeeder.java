package com.oaktree.estate.config;

import com.oaktree.estate.common.AuditContext;
import com.oaktree.estate.domain.*;
import com.oaktree.estate.repository.*;
import com.oaktree.estate.service.SettingsService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final SiteSettingRepository siteSettingRepository;
    private final CountryRepository countryRepository;
    private final StateRepository stateRepository;
    private final CityRepository cityRepository;
    private final PropertyTypeRepository typeRepository;
    private final CategoryRepository categoryRepository;
    private final FeatureRepository featureRepository;
    private final AccountRepository accountRepository;
    private final PackagePlanRepository packageRepository;
    private final TestimonialRepository testimonialRepository;
    private final PostCategoryRepository postCategoryRepository;
    private final PostRepository postRepository;
    private final PageRepository pageRepository;
    private final MediaFolderRepository mediaFolderRepository;
    private final PropertyRepository propertyRepository;
    private final ReviewRepository reviewRepository;
    private final MediaFileRepository mediaFileRepository;
    private final ConsultationRepository consultationRepository;
    private final ContactMessageRepository contactMessageRepository;
    private final NewsletterSubscriberRepository newsletterSubscriberRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        ensureDefaults();
        if (accountRepository.count() > 0) {
            log.info("OakTree Estates seed data already present — skipping seeder.");
            return;
        }
        log.info("Seeding OakTree Estates demo data...");

        seedSettings();
        Map<String, State> states = seedLocations();
        Map<String, PropertyType> types = seedPropertyTypes();
        Map<String, Category> categories = seedCategories();
        Map<String, Feature> features = seedFeatures();
        Account admin = seedAdmin();
        Map<String, Account> agents = seedAgents();
        Account demoUser = seedBuyer();
        List<Account> reviewers = seedReviewers();
        seedPackages();
        seedTestimonials();
        Map<String, PostCategory> postCategories = seedPostCategories();
        seedPosts(postCategories, admin);
        seedPages();
        seedProperties(states, types, categories, features, agents);
        seedReviews(reviewers);

        log.info("Seed complete: {} properties, {} accounts, {} posts.",
                propertyRepository.count(), accountRepository.count(), postRepository.count());
    }

    private void ensureDefaults() {
        if (mediaFolderRepository.count() == 0) {
            List<String> folders = List.of("Properties", "Accounts", "News", "Banners", "Documents", "Testimonials", "General");
            for (String name : folders) {
                mediaFolderRepository.save(MediaFolder.builder()
                        .name(name)
                        .slug(com.oaktree.estate.common.SlugUtils.slugify(name))
                        .build());
            }
            log.info("Seeded {} default media folders.", folders.size());
        }
        for (Page page : pageRepository.findAll()) {
            boolean dirty = false;
            if (page.getTemplate() == null || page.getTemplate().isBlank()) {
                page.setTemplate("Default");
                dirty = true;
            }
            if (page.getCreatedAt() == null) {
                page.setCreatedAt(LocalDateTime.now());
                dirty = true;
            }
            if (dirty) {
                pageRepository.save(page);
            }
        }
        backfillPropertyLocations();
        backfillAudit(siteSettingRepository);
        backfillAudit(countryRepository);
        backfillAudit(stateRepository);
        backfillAudit(cityRepository);
        backfillAudit(typeRepository);
        backfillAudit(categoryRepository);
        backfillAudit(featureRepository);
        backfillAudit(accountRepository);
        backfillAudit(packageRepository);
        backfillAudit(testimonialRepository);
        backfillAudit(postCategoryRepository);
        backfillAudit(postRepository);
        backfillAudit(pageRepository);
        backfillAudit(mediaFolderRepository);
        backfillAudit(mediaFileRepository);
        backfillAudit(propertyRepository);
        backfillAudit(reviewRepository);
        backfillAudit(consultationRepository);
        backfillAudit(contactMessageRepository);
        backfillAudit(newsletterSubscriberRepository);
        backfillAudit(transactionRepository);
    }

    private void backfillPropertyLocations() {
        for (Property property : propertyRepository.findAll()) {
            City city = property.getCity();
            if (city == null) {
                continue;
            }
            boolean dirty = false;
            if (property.getState() == null && city.getState() != null) {
                property.setState(city.getState());
                dirty = true;
            }
            Country country = city.getCountry() != null ? city.getCountry()
                    : (city.getState() != null ? city.getState().getCountry() : null);
            if (property.getCountry() == null && country != null) {
                property.setCountry(country);
                dirty = true;
            }
            if (dirty) {
                propertyRepository.save(property);
            }
        }
    }

    private <T extends AuditableEntity> void backfillAudit(JpaRepository<T, ?> repository) {
        LocalDateTime now = LocalDateTime.now();
        for (T entity : repository.findAll()) {
            boolean dirty = false;
            if (entity.getCreatedAt() == null) {
                entity.setCreatedAt(now);
                dirty = true;
            }
            if (entity.getCreatedBy() == null || entity.getCreatedBy().isBlank()) {
                entity.setCreatedBy(AuditContext.SYSTEM);
                dirty = true;
            }
            if (entity.getUpdatedAt() == null) {
                entity.setUpdatedAt(entity.getCreatedAt());
                dirty = true;
            }
            if (entity.getUpdatedBy() == null || entity.getUpdatedBy().isBlank()) {
                entity.setUpdatedBy(entity.getCreatedBy());
                dirty = true;
            }
            if (dirty) {
                repository.save(entity);
            }
        }
    }

    private void seedSettings() {
        SettingsService.DEFAULTS.forEach((key, value) ->
                siteSettingRepository.save(SiteSetting.builder().key(key).value(value).groupName("general").build()));
    }

    private State state(String name, String abbr, Country country) {
        return stateRepository.save(State.builder().name(name).abbreviation(abbr).country(country).build());
    }

    private Map<String, State> seedLocations() {
        Country us = countryRepository.save(Country.builder()
                .name("United States").nationality("American").code("US").dialCode("+1").featured(true).build());
        Country ca = countryRepository.save(Country.builder()
                .name("Canada").nationality("Canadian").code("CA").dialCode("+1").featured(true).build());

        Map<String, State> states = new LinkedHashMap<>();
        states.put("NJ", state("New Jersey", "NJ", us));
        states.put("IL", state("Illinois", "IL", us));
        states.put("MO", state("Missouri", "MO", us));
        states.put("VA", state("Virginia", "VA", us));
        states.put("CO", state("Colorado", "CO", us));
        states.put("AZ", state("Arizona", "AZ", us));
        states.put("TX", state("Texas", "TX", us));
        states.put("OR", state("Oregon", "OR", us));
        states.put("NC", state("North Carolina", "NC", us));
        states.put("FL", state("Florida", "FL", us));
        states.put("ON", state("Ontario", "ON", ca));

        city("Newark", "newark", "NJ", us, "40.7357", "-74.1724", "/images/cities/city-01.jpg", true);
        city("Peoria", "peoria", "IL", us, "40.6936", "-89.5890", "/images/cities/city-02.jpg", true);
        city("O'Fallon", "ofallon", "MO", us, "38.8106", "-90.6998", "/images/cities/city-03.jpg", true);
        city("Hampton", "hampton", "VA", us, "37.0299", "-76.3452", "/images/cities/city-04.jpg", true);
        city("Lakewood", "lakewood", "CO", us, "39.7047", "-105.0814", "/images/cities/city-05.jpg", true);
        city("Mesa", "mesa", "AZ", us, "33.4152", "-111.8315", "/images/cities/city-06.jpg", true);
        city("Austin", "austin", "TX", us, "30.2672", "-97.7431", "/images/cities/city-04.jpg", false);
        city("Portland", "portland", "OR", us, "45.5152", "-122.6784", "/images/cities/city-02.jpg", false);
        city("Charlotte", "charlotte", "NC", us, "35.2271", "-80.8431", "/images/cities/city-03.jpg", false);
        city("Tampa", "tampa", "FL", us, "27.9506", "-82.4572", "/images/cities/city-01.jpg", false);
        city("Phoenix", "phoenix", "AZ", us, "33.4484", "-112.0740", "/images/cities/city-05.jpg", false);
        city("Toronto", "toronto", "ON", ca, "43.6532", "-79.3832", "/images/cities/city-06.jpg", false);
        return states;
    }

    private void city(String name, String slug, String stateAbbr, Country country,
                      String lat, String lng, String image, boolean featured) {
        State state = stateRepository.findByAbbreviation(stateAbbr).orElseThrow();
        cityRepository.save(City.builder()
                .name(name).slug(slug).state(state).country(country)
                .latitude(new BigDecimal(lat)).longitude(new BigDecimal(lng))
                .imageUrl(image).featured(featured).build());
    }

    private Map<String, PropertyType> seedPropertyTypes() {
        Map<String, PropertyType> types = new LinkedHashMap<>();
        types.put("sale", typeRepository.save(PropertyType.builder()
                .name("For Sale").code("sale").slug("sale").sortOrder(1).build()));
        types.put("rent", typeRepository.save(PropertyType.builder()
                .name("For Rent").code("rent").slug("rent").sortOrder(2).build()));
        return types;
    }

    private Map<String, Category> seedCategories() {
        Map<String, Category> map = new LinkedHashMap<>();
        String[][] rows = {
                {"Apartment", "apartment", "building-2", "City-centre living with shared amenities and low maintenance.", "1"},
                {"Villa", "villa", "landmark", "Private, spacious homes with gardens and premium finishes.", "2"},
                {"Condo", "condo", "building", "Own your space in managed communities with resort-style perks.", "3"},
                {"House", "house", "house", "Family-friendly standalone homes with room to grow.", "4"},
                {"Land", "land", "trees", "Building plots and development-ready parcels in growing areas.", "5"},
                {"Commercial property", "commercial-property", "store", "Offices, retail units and mixed-use spaces for your business.", "6"}
        };
        for (String[] r : rows) {
            map.put(r[1], categoryRepository.save(Category.builder()
                    .name(r[0]).slug(r[1]).icon(r[2]).description(r[3]).sortOrder(Integer.parseInt(r[4])).build()));
        }
        return map;
    }

    private Map<String, Feature> seedFeatures() {
        Map<String, Feature> map = new LinkedHashMap<>();
        String[][] rows = {
                {"Wifi", "wifi", "wifi"},
                {"Parking", "parking", "car"},
                {"Swimming pool", "swimming-pool", "waves"},
                {"Balcony", "balcony", "building"},
                {"Garden", "garden", "trees"},
                {"Security", "security", "shield-check"},
                {"Fitness center", "fitness-center", "dumbbell"},
                {"Air Conditioning", "air-conditioning", "wind"},
                {"Central Heating", "central-heating", "flame"},
                {"Laundry Room", "laundry-room", "washing-machine"},
                {"Pets Allow", "pets-allow", "paw-print"},
                {"Spa & Massage", "spa-massage", "sparkles"}
        };
        for (String[] r : rows) {
            map.put(r[1], featureRepository.save(Feature.builder().name(r[0]).slug(r[1]).icon(r[2]).build()));
        }
        return map;
    }

    private Account createAccount(String first, String last, String username, String email, String rawPassword,
                                  String phone, String avatar, String description, boolean featured,
                                  int credits, String... roles) {
        Account account = Account.builder()
                .firstName(first).lastName(last).username(username).email(email)
                .password(passwordEncoder.encode(rawPassword)).phone(phone)
                .avatarUrl(avatar).description(description)
                .featured(featured).credits(credits).enabled(true)
                .roles(new LinkedHashSet<>(Arrays.asList(roles)))
                .build();
        account.setCreatedAt(LocalDateTime.now().minusDays(240));
        return accountRepository.save(account);
    }

    private Account seedAdmin() {
        return createAccount("Avery", "Morgan", "admin", "admin@oaktreeestate.com", "Admin@123",
                "+1 246-345-0100", "/images/agents/agent-07.jpg",
                "Platform administrator at OakTree Estates, keeping listings accurate and the community thriving.",
                false, 999, "ADMIN");
    }

    private Map<String, Account> seedAgents() {
        String agentPassword = "Agent@123";
        String[][] rows = {
                {"Lonny", "Swift", "thesky9", "agent@thesky9.com", "/images/agents/agent-01.jpg", "false",
                        "Lonny specialises in family homes across Newark and the wider New Jersey commuter belt, with a calm, data-led approach to negotiation."},
                {"Destin", "Abshire", "fernkuhlman", "fernkuhlman@oaktreeestate.com", "/images/agents/agent-02.jpg", "false",
                        "Destin helps first-time buyers and landlords in Peoria find practical homes with strong long-term value."},
                {"America", "Gottlieb", "okeefetanner", "okeefetanner@oaktreeestate.com", "/images/agents/agent-03.jpg", "true",
                        "America leads our O'Fallon team and is known for matching busy families with homes that fit their daily rhythm."},
                {"Daphney", "McDermott", "vcollins", "vcollins@oaktreeestate.com", "/images/agents/agent-04.jpg", "false",
                        "Daphney brings eight years of local insight to every viewing, from starter condos to forever homes."},
                {"Nikita", "Bechtelar", "johnstonisabel", "johnstonisabel@oaktreeestate.com", "/images/agents/agent-05.jpg", "true",
                        "Nikita represents premium villas and retreat-style homes across Missouri, with a sharp eye for detail."},
                {"Alexandro", "Mayer", "ernesto89", "ernesto89@oaktreeestate.com", "/images/agents/agent-06.jpg", "false",
                        "Alexandro guides renters and buyers through Hampton's coastal neighbourhoods with honest, straight-talking advice."},
                {"Jonathan", "Koss", "gilbertbahringer", "gilbertbahringer@oaktreeestate.com", "/images/agents/agent-07.jpg", "true",
                        "Jonathan founded our Lakewood desk and pairs market analytics with a genuinely personal service."},
                {"Alysha", "Kohler", "kesslersandra", "kesslersandra@oaktreeestate.com", "/images/agents/agent-08.jpg", "false",
                        "Alysha loves helping people right-size their lives, whether that means a first apartment or a forever home."},
                {"Ashleigh", "Bauch", "zmarvin", "zmarvin@oaktreeestate.com", "/images/agents/agent-09.jpg", "true",
                        "Ashleigh leads Mesa's luxury collection and negotiates quietly and effectively on behalf of every client."},
                {"Gennaro", "Mayert", "floyd10", "floyd10@oaktreeestate.com", "/images/agents/agent-10.jpg", "false",
                        "Gennaro covers Phoenix, Mesa and the East Valley with a focus on new-builds and investment properties."}
        };
        Map<String, Account> agents = new LinkedHashMap<>();
        int phone = 1;
        for (String[] r : rows) {
            Account account = createAccount(r[0], r[1], r[2], r[3], agentPassword,
                    String.format("+1 246-345-01%02d", phone++), r[4], r[6], Boolean.parseBoolean(r[5]), 10, "AGENT");
            agents.put(r[2], account);
        }
        return agents;
    }

    private Account seedBuyer() {
        return createAccount("Jordan", "Blake", "demo", "demo@oaktreeestate.com", "Demo@123",
                "+1 246-345-0200", "/images/testimonials/person-01.jpg",
                "Looking for a bright family home with a garden, somewhere close to good schools and a good coffee.", false, 1, "USER");
    }

    private List<Account> seedReviewers() {
        String[][] rows = {
                {"Mia", "Carter", "mia.carter", "mia.carter@example.com"},
                {"Ethan", "Brooks", "ethan.brooks", "ethan.brooks@example.com"},
                {"Sophia", "Nguyen", "sophia.nguyen", "sophia.nguyen@example.com"},
                {"Liam", "O'Connor", "liam.oconnor", "liam.oconnor@example.com"},
                {"Grace", "Patel", "grace.patel", "grace.patel@example.com"},
                {"Noah", "Bennett", "noah.bennett", "noah.bennett@example.com"}
        };
        List<Account> reviewers = new ArrayList<>();
        for (String[] r : rows) {
            reviewers.add(createAccount(r[0], r[1], r[2], r[3], "Demo@123", null, null,
                    "Verified OakTree community member.", false, 0, "USER"));
        }
        return reviewers;
    }

    private void seedPackages() {
        packageRepository.save(PackagePlan.builder()
                .name("Free First Post").price(BigDecimal.ZERO).credits(1).currency("USD")
                .description("Publish your first property at no cost and see how buyers respond.")
                .defaultPackage(false).featured(false).sortOrder(1)
                .features(List.of("1 active property listing", "30-day listing visibility",
                        "Standard search placement", "Basic enquiry form", "Community support"))
                .build());
        packageRepository.save(PackagePlan.builder()
                .name("Single Post").price(new BigDecimal("250")).credits(1).currency("USD")
                .description("Perfect for selling or renting a single property with more exposure.")
                .defaultPackage(true).featured(false).sortOrder(2)
                .features(List.of("1 active property listing", "60-day listing visibility",
                        "Priority search placement", "Direct enquiries and consultation requests",
                        "Listing performance insights"))
                .build());
        packageRepository.save(PackagePlan.builder()
                .name("5 Posts").price(new BigDecimal("1000")).credits(5).currency("USD")
                .discount(20).durationDays(90)
                .description("Save 20% and list a small portfolio across multiple cities.")
                .defaultPackage(false).featured(true).sortOrder(3)
                .features(List.of("5 active property listings", "90-day listing visibility",
                        "Featured placement in search", "Dedicated agent profile badge",
                        "Listing performance insights", "Priority email support"))
                .build());
    }

    private void seedTestimonials() {
        String[][] rows = {
                {"Adam Williams", "CEO", "Microwoft", "/images/testimonials/person-01.jpg",
                        "We sold our warehouse conversion in under three weeks. The photography, pricing advice and weekly updates made the whole process feel effortless."},
                {"Retha Deowalim", "CEO", "Applewood Homes", "/images/testimonials/person-02.jpg",
                        "OakTree found us a rental that ticked every box — pet-friendly, close to school and genuinely bright. Our agent listened instead of pushing."},
                {"Sam J. Wasim", "Founder", "Pio Studio", "/images/testimonials/person-03.jpg",
                        "As a first-time buyer I had a hundred questions. Every one was answered the same day, and the transparent fee breakdown built real trust."},
                {"Usan Gulwarm", "CEO", "Facewarm", "/images/testimonials/person-04.jpg",
                        "The dashboard makes managing our listings simple, and the quality of enquiries has improved noticeably since we upgraded our package."},
                {"Shilpa Shethy", "COO", "Zapple Living", "/images/testimonials/person-05.jpg",
                        "A polished, honest experience from first viewing to handover. The team's local knowledge of Lakewood saved us weeks of searching."}
        };
        int order = 1;
        for (String[] r : rows) {
            testimonialRepository.save(Testimonial.builder()
                    .name(r[0]).position(r[1]).company(r[2]).avatarUrl(r[3]).content(r[4]).star(5).sortOrder(order++).build());
        }
    }

    private Map<String, PostCategory> seedPostCategories() {
        Map<String, PostCategory> map = new LinkedHashMap<>();
        map.put("latest-news", postCategoryRepository.save(PostCategory.builder()
                .name("Latest news").slug("latest-news").description("Market updates, platform news and practical buying advice.").build()));
        map.put("house-architecture", postCategoryRepository.save(PostCategory.builder()
                .name("House architecture").slug("house-architecture").description("How good design shapes the way we live at home.").build()));
        map.put("house-design", postCategoryRepository.save(PostCategory.builder()
                .name("House design").slug("house-design").description("Styling ideas and design choices that add everyday joy.").build()));
        map.put("building-materials", postCategoryRepository.save(PostCategory.builder()
                .name("Building materials").slug("building-materials").description("Durable, sustainable materials worth considering.").build()));
        return map;
    }

    private void seedPosts(Map<String, PostCategory> categories, Account admin) {
        LocalDateTime now = LocalDateTime.now();
        post("Why people choose OakTree to list their homes", "why-people-choose-oaktree-to-list-their-homes",
                "Clear pricing, beautiful presentation and a dashboard that keeps sellers in control — here is what makes listing with OakTree different.",
                "latest-news", "/images/blog/blog-01.jpg", true, 2, admin,
                "Selling a home is one of the biggest financial decisions most of us ever make. Yet the traditional process often feels opaque: vague valuations, slow feedback and paperwork that arrives in a blur. We built OakTree Estates to change that.\n\n"
                        + "Every listing starts with a clear, data-backed price range based on recent comparable sales in your neighbourhood. You choose the package that fits, and our team helps you present the property at its best with thoughtful photography and honest copy.\n\n"
                        + "Once you are live, your dashboard shows views, enquiries and consultation requests in real time. There are no hidden fees and no chasing for updates — you can see exactly how your listing is performing and message your agent in a couple of clicks.\n\n"
                        + "The result is simple: more qualified buyers, less stress and a sale that feels like a well-managed project rather than a gamble.");
        post("Small-space architecture that still feels generous",
                "small-space-architecture-that-still-feels-generous",
                "Great architecture is not about square footage alone. These principles make compact homes live much larger.",
                "house-architecture", "/images/blog/blog-02.jpg", false, 5, admin,
                "The most memorable small homes share a few quiet tricks. First, they borrow light: tall windows, pale walls and carefully placed mirrors push daylight deep into the plan.\n\n"
                        + "Second, they keep sightlines long. Removing unnecessary partitions and choosing low, slim furniture lets the eye travel from room to room, which instantly makes a space feel calmer and bigger.\n\n"
                        + "Third, they hide storage in plain sight. Floor-to-ceiling cabinetry, integrated benches and a consistent palette mean the essentials disappear, leaving the architecture to breathe.\n\n"
                        + "Before you knock anything down, sketch how you actually move through the day. Good small-space design follows those routines — and leaves room for a little delight.");
        post("Five design upgrades buyers notice first",
                "five-design-upgrades-buyers-notice-first",
                "You do not need a full renovation to impress. These five high-impact touches consistently seal the deal.",
                "house-design", "/images/blog/blog-03.jpg", false, 8, admin,
                "Buyers decide how a home feels within seconds. A bright, uncluttered entrance sets the tone immediately, so fresh paint, a clean doorstep and a well-placed light can outperform a costly remodel.\n\n"
                        + "In the kitchen, hardware and lighting go further than new cabinets. Swapping dated handles and adding warm task lighting lifts the whole room without touching the layout.\n\n"
                        + "Bathrooms benefit from a calm, hotel-like palette: crisp white towels, a new showerhead and consistent fixtures make small rooms feel cared for.\n\n"
                        + "Finally, connect the indoors to the outdoors. A tidy balcony or garden with a clear purpose — a reading chair, a small dining table — helps buyers imagine their own life there.");
        post("Choosing sustainable materials without blowing the budget",
                "choosing-sustainable-materials-without-blowing-the-budget",
                "From reclaimed timber to thoughtful insulation choices, sustainable building is more approachable than it looks.",
                "building-materials", "/images/blog/blog-04.jpg", false, 11, admin,
                "Sustainability in construction is less about a single wonder product and more about choosing materials that last. Durable options reduce waste over a home's lifetime, which is often the greenest choice of all.\n\n"
                        + "Reclaimed timber flooring and locally sourced stone lower transport emissions while adding character that new materials struggle to match. If the budget is tight, use them as accents rather than throughout.\n\n"
                        + "Insulation is the invisible hero. Upgrading loft and cavity insulation typically delivers a faster payback than solar panels and makes every room more comfortable.\n\n"
                        + "Finally, plan for the future: simple layouts, natural ventilation and materials that age gracefully will keep a home efficient, lovable and valuable for decades.");
        post("How to price your property in a shifting market",
                "how-to-price-your-property-in-a-shifting-market",
                "A practical framework for setting a competitive asking price when interest rates and buyer confidence are moving.",
                "latest-news", "/images/blog/blog-05.jpg", false, 14, admin,
                "Pricing is the single biggest lever in any sale. Start with recent sold comparables within roughly a mile of your home, focusing on properties of similar size, condition and outdoor space.\n\n"
                        + "Next, separate facts from emotion. Your buyer is comparing your home to the other three or four active listings on the same street; a strong price reflects that competition, not the memories you have made there.\n\n"
                        + "In a quieter market, think about launch strategy. Pricing slightly below the most obvious round number tends to attract more viewings, which creates competition and protects your negotiating position.\n\n"
                        + "Finally, review weekly. If you have plenty of viewings but no offers, the feedback is usually about condition or presentation. If you have few viewings at all, the price is the message.");
        post("Reading a floor plan like an architect",
                "reading-a-floor-plan-like-an-architect",
                "Learn the key clues hidden in every floor plan — from circulation to light — before your next viewing.",
                "house-architecture", "/images/blog/blog-06.jpg", false, 18, admin,
                "A floor plan is much more than room sizes. Start by tracing how you would carry groceries from the entrance to the kitchen, or walk from the sofa to the bathroom — architects call this circulation, and awkward routes make a home feel cramped.\n\n"
                        + "Next, look at door swings and window positions. Doors that collide with furniture or block light are a warning sign, while a clear visual line from the living area to daylight makes a space feel generous.\n\n"
                        + "Check the orientation: south and west windows bring afternoon warmth and evening light, while north light is soft and consistent — ideal for studios and kitchens.\n\n"
                        + "Finally, compare the listed square footage with the usable rooms. Wide, well-proportioned spaces are worth far more than a long corridor of narrow rectangles.");
        post("How to prepare your home for photography",
                "how-to-prepare-your-home-for-photography",
                "Small, inexpensive preparations make a measurable difference to how quickly a listing attracts qualified viewings.",
                "house-design", "/images/blog/blog-07.jpg", false, 22, admin,
                "Before the photographer arrives, walk through each room with a basket in hand and clear away daily clutter: keys, cables, dish soap and stray shoes. Think of the camera as capturing the room's promise, not your routine.\n\n"
                        + "Open every curtain and switch on all lamps. Natural light mixed with warm lamplight makes rooms feel inviting and balanced, even on a cloudy day.\n\n"
                        + "Style the key spaces lightly. Fresh flowers on the dining table, a folded throw on the sofa and crisp linen on the beds add warmth without looking staged.\n\n"
                        + "Last, give the outdoors the same attention as the interior. Sweep the porch, trim any shrub blocking a window and clear the driveway — the first photo buyers see is usually the front of the home.");
        post("A practical guide to renovation permits",
                "a-practical-guide-to-renovation-permits",
                "Which projects typically require approval, what documents to gather, and how to keep timelines realistic.",
                "building-materials", "/images/blog/blog-08.jpg", false, 27, admin,
                "Not every improvement needs approval, but structural changes, new extensions, significant electrical work and some outdoor structures usually do. When in doubt, contact your local building department before you order materials.\n\n"
                        + "Start by collecting your title documents, existing site or floor plans and a short description of the work. For larger projects, a licensed architect or engineer can prepare drawings that make the review process smoother.\n\n"
                        + "Expect the process to take time. Simple interior remodels can be approved in days, while extensions may take several weeks and involve neighbour notification.\n\n"
                        + "Finally, keep every approval and inspection record in one folder. Future buyers — and your insurer — will thank you for a clear paper trail.");
    }

    private void post(String title, String slug, String description, String categorySlug, String image,
                      boolean featured, int daysAgo, Account author, String content) {
        PostCategory category = postCategoryRepository.findBySlug(categorySlug).orElseThrow();
        Post post = Post.builder()
                .title(title).slug(slug).description(description).content(content)
                .category(category).imageUrl(image).featured(featured).published(true)
                .author(author).build();
        post.setCreatedAt(LocalDateTime.now().minusDays(daysAgo));
        postRepository.save(post);
    }

    private void seedPages() {
        page("about-us", "About OakTree Estates",
                "A modern real-estate marketplace built on local expertise, clear pricing and a genuinely human experience.",
                "/images/blog/blog-05.jpg",
                "OakTree Estates began with a simple idea: buying, selling or renting a home should feel calm, transparent and genuinely human. Today our network of local experts helps families and investors find the right place at the right price, backed by clear data and honest advice.\n\n"
                        + "We are deliberately different from the old-fashioned listing portals. Every property is verified, every agent is accountable to their local community, and every fee is shown up front. Our platform brings together search, consultation, listing management and market insight in one beautifully simple place.\n\n"
                        + "Whether you are a first-time buyer, an experienced investor or a family preparing to sell, you get the same thing: a dedicated expert who knows the neighbourhood, a dashboard that keeps you informed and a process designed to remove surprises.\n\n"
                        + "Our mission is to make property feel personal again — powered by modern tools, grounded in local trust.");
        page("terms-conditions", "Terms & Conditions",
                "The terms that govern your use of OakTree Estates, our listings and our agent services.",
                "/images/blog/blog-06.jpg",
                "1. Acceptance of these terms\nBy accessing or using OakTree Estates you agree to these Terms & Conditions and to our Cookie Policy. If you do not agree, please do not use the platform.\n\n"
                        + "2. Listings and listings credits\nUsers may create property listings using the credits included with their account or purchased through a package. Listings are reviewed by our team before publication. We may reject or remove content that is misleading, unlawful or inaccurate.\n\n"
                        + "3. Accounts and responsibilities\nYou are responsible for keeping your login details secure and for all activity under your account. Information you provide about a property must be accurate and you must be entitled to advertise it.\n\n"
                        + "4. Reviews and communications\nReviews must reflect genuine experiences. Messages sent through our contact or consultation forms are shared with the relevant agent so they can respond.\n\n"
                        + "5. Limitation of liability\nOakTree Estates provides the platform as a marketplace. We do not act as your legal representative and we recommend independent advice before entering into any property transaction.\n\n"
                        + "6. Changes to these terms\nWe may update these terms from time to time. Continued use of the platform after an update means you accept the revised terms.");
        page("cookie-policy", "Cookie Policy",
                "How we use cookies and local storage to keep OakTree Estates working and to remember your preferences.",
                "/images/blog/blog-07.jpg",
                "This Cookie Policy explains how OakTree Estates uses cookies and similar technologies, including browser local storage, to improve your experience.\n\n"
                        + "1. Strictly necessary cookies\nEssential cookies keep you signed in and protect your account while you manage listings, enquiries and packages.\n\n"
                        + "2. Preferences and local storage\nWe store preferences such as your selected light or dark colour theme, saved wishlist and recently viewed properties directly in your browser so they are available the next time you visit.\n\n"
                        + "3. Analytics\nAggregated usage information helps us understand which pages and features are most useful so we can improve the experience for everyone. We do not sell personal information.\n\n"
                        + "4. Managing cookies\nYou can clear or block cookies and local storage through your browser settings. Clearing local storage will remove your saved wishlist and recently viewed history.\n\n"
                        + "Questions about privacy? Contact our team at hello@oaktreeestate.com and we will be glad to help.");
    }

    private void page(String slug, String title, String description, String image, String content) {
        pageRepository.save(Page.builder()
                .slug(slug).title(title).description(description).imageUrl(image).content(content).published(true).build());
    }

    private record PropertySeed(String name, String city, String category, String type, String price,
                                int beds, int baths, int floors, int square, int year, String label,
                                boolean featured, boolean canInvest, List<String> features, List<String> images,
                                String agent, double lat, double lng, String description) {
    }

    private void seedProperties(Map<String, State> states, Map<String, PropertyType> types,
                                Map<String, Category> categories, Map<String, Feature> features,
                                Map<String, Account> agents) {
        List<PropertySeed> seeds = List.of(
                new PropertySeed("6007 Applegate Lane", "newark", "house", "sale", "589000", 4, 3, 2, 2450, 1998, "New", true, true,
                        List.of("wifi", "parking", "garden", "security", "central-heating", "laundry-room"),
                        List.of("/images/properties/prop-01.jpg", "/images/properties/prop-18.jpg", "/images/properties/prop-19.jpg", "/images/properties/prop-20.jpg"),
                        "thesky9", 40.7450, -74.1850,
                        "A warm, light-filled family house on a quiet tree-lined street, with a renovated kitchen that opens straight onto a fenced backyard — ideal for growing families who want space without leaving Newark."),
                new PropertySeed("2721 Lindsay Avenue", "peoria", "apartment", "rent", "1850", 2, 2, 1, 1080, 2016, "Open house", true, false,
                        List.of("wifi", "parking", "balcony", "air-conditioning", "fitness-center", "security"),
                        List.of("/images/properties/prop-02.jpg", "/images/properties/prop-21.jpg", "/images/properties/prop-22.jpg", "/images/properties/prop-11.jpg"),
                        "fernkuhlman", 40.7020, -89.6010,
                        "Smartly designed two-bedroom apartment with a sunny corner balcony and a flexible work-from-home nook, steps from Peoria's riverfront cafés and trails."),
                new PropertySeed("2203 7th Street Road", "peoria", "condo", "sale", "274500", 3, 2, 1, 1520, 2009, "Price drop", true, false,
                        List.of("parking", "wifi", "balcony", "security", "laundry-room"),
                        List.of("/images/properties/prop-03.jpg", "/images/properties/prop-23.jpg", "/images/properties/prop-24.jpg", "/images/properties/prop-05.jpg"),
                        "okeefetanner", 40.6810, -89.5740,
                        "Move-in-ready condo with generous storage, a modern galley kitchen and a calm balcony view — a low-maintenance option that still feels like a real home."),
                new PropertySeed("7431 Candace Way", "ofallon", "house", "sale", "425000", 4, 3, 2, 2680, 2004, "New", true, true,
                        List.of("parking", "garden", "air-conditioning", "central-heating", "laundry-room", "pets-allow"),
                        List.of("/images/properties/prop-04.jpg", "/images/properties/prop-25.jpg", "/images/properties/prop-26.jpg", "/images/properties/prop-27.jpg"),
                        "vcollins", 38.8230, -90.7120,
                        "Spacious four-bedroom house with an open-plan living area, a large garden and a finished lower level that works beautifully as a guest suite or studio."),
                new PropertySeed("8502 Madrone Avenue", "ofallon", "villa", "sale", "879000", 5, 4, 2, 3960, 2012, "Luxury", true, true,
                        List.of("swimming-pool", "garden", "security", "fitness-center", "spa-massage", "air-conditioning", "parking", "wifi"),
                        List.of("/images/properties/prop-05.jpg", "/images/properties/prop-28.jpg", "/images/properties/prop-10.jpg", "/images/properties/prop-13.jpg"),
                        "johnstonisabel", 38.7930, -90.6790,
                        "An elegant five-bedroom villa built for entertaining, with a resort-style pool, a chef's kitchen, a spa suite and mature landscaping in a sought-after O'Fallon enclave."),
                new PropertySeed("1745 T Street Southeast", "hampton", "house", "rent", "2650", 4, 3, 2, 2210, 1994, "Open house", true, false,
                        List.of("parking", "garden", "wifi", "laundry-room", "pets-allow", "central-heating"),
                        List.of("/images/properties/prop-06.jpg", "/images/properties/prop-18.jpg", "/images/properties/prop-24.jpg", "/images/properties/prop-12.jpg"),
                        "ernesto89", 37.0410, -76.3320,
                        "Charming coastal-inspired house with a wide front porch, sunlit living room and a fenced garden — a wonderful rental for families near Hampton's schools and beaches."),
                new PropertySeed("81 Seaton Place Northwest", "hampton", "apartment", "rent", "1495", 1, 1, 1, 760, 2018, "New", true, false,
                        List.of("wifi", "air-conditioning", "fitness-center", "security", "balcony"),
                        List.of("/images/properties/prop-07.jpg", "/images/properties/prop-14.jpg", "/images/properties/prop-20.jpg", "/images/properties/prop-25.jpg"),
                        "gilbertbahringer", 37.0180, -76.3560,
                        "Bright one-bedroom apartment with floor-to-ceiling windows, a compact balcony and hotel-style amenities in the heart of Hampton."),
                new PropertySeed("802 Madison Street Northwest", "lakewood", "house", "sale", "642000", 3, 3, 2, 2140, 2001, "Price drop", true, true,
                        List.of("parking", "garden", "central-heating", "air-conditioning", "laundry-room", "security"),
                        List.of("/images/properties/prop-08.jpg", "/images/properties/prop-19.jpg", "/images/properties/prop-26.jpg", "/images/properties/prop-17.jpg"),
                        "kesslersandra", 39.7160, -105.0930,
                        "Classic three-bedroom house on a friendly Lakewood street, featuring a vaulted-ceiling living room, updated baths and a backyard made for slow Sunday mornings."),
                new PropertySeed("2811 Battery Place Northwest", "lakewood", "condo", "sale", "318000", 2, 2, 1, 1190, 2015, "New", true, false,
                        List.of("parking", "wifi", "balcony", "fitness-center", "air-conditioning", "security"),
                        List.of("/images/properties/prop-09.jpg", "/images/properties/prop-15.jpg", "/images/properties/prop-21.jpg", "/images/properties/prop-03.jpg"),
                        "zmarvin", 39.6920, -105.0700,
                        "Contemporary two-bedroom condo with an open kitchen, plentiful natural light and easy access to Lakewood's parks, shops and light rail."),
                new PropertySeed("1508 Massachusetts Avenue Southeast", "mesa", "villa", "sale", "745000", 4, 4, 2, 3280, 2010, "Luxury", true, true,
                        List.of("swimming-pool", "garden", "spa-massage", "security", "air-conditioning", "parking"),
                        List.of("/images/properties/prop-10.jpg", "/images/properties/prop-28.jpg", "/images/properties/prop-13.jpg", "/images/properties/prop-16.jpg"),
                        "floyd10", 33.4290, -111.8460,
                        "Desert-modern villa with a private pool, shaded terrace and panoramic Mesa views — designed for relaxed indoor-outdoor living all year round."),
                new PropertySeed("1427 South Carolina Avenue Southeast", "mesa", "house", "sale", "498000", 4, 3, 2, 2520, 2006, null, false, false,
                        List.of("parking", "garden", "air-conditioning", "central-heating", "laundry-room", "wifi"),
                        List.of("/images/properties/prop-11.jpg", "/images/properties/prop-18.jpg", "/images/properties/prop-27.jpg", "/images/properties/prop-22.jpg"),
                        "thesky9", 33.4010, -111.8180,
                        "Practical, well-maintained family home with a sunny breakfast area, separate laundry room and a roomy covered patio for weekend barbecues."),
                new PropertySeed("127 Grand Heron Drive", "newark", "apartment", "rent", "2100", 2, 2, 1, 1120, 2019, "New", false, false,
                        List.of("wifi", "parking", "balcony", "fitness-center", "security", "air-conditioning"),
                        List.of("/images/properties/prop-12.jpg", "/images/properties/prop-14.jpg", "/images/properties/prop-23.jpg", "/images/properties/prop-19.jpg"),
                        "okeefetanner", 40.7280, -74.1620,
                        "Sleek city apartment offering two bedrooms, a dedicated parking bay and premium building amenities — perfect for professionals who value time."),
                new PropertySeed("1515 Chandlee Avenue", "austin", "house", "sale", "559000", 4, 3, 2, 2610, 2003, "Open house", false, true,
                        List.of("parking", "garden", "wifi", "air-conditioning", "laundry-room", "pets-allow"),
                        List.of("/images/properties/prop-13.jpg", "/images/properties/prop-26.jpg", "/images/properties/prop-20.jpg", "/images/properties/prop-18.jpg"),
                        "johnstonisabel", 30.2790, -97.7290,
                        "Friendly Austin house with a wide yard, covered patio and airy open-plan kitchen and living area, close to local schools and weekend markets."),
                new PropertySeed("4113 Holiday Drive", "tampa", "condo", "rent", "2250", 3, 2, 1, 1430, 2014, null, false, false,
                        List.of("swimming-pool", "wifi", "balcony", "fitness-center", "security", "air-conditioning"),
                        List.of("/images/properties/prop-14.jpg", "/images/properties/prop-21.jpg", "/images/properties/prop-12.jpg", "/images/properties/prop-24.jpg"),
                        "gilbertbahringer", 27.9620, -82.4440,
                        "Resort-style condo with a community pool, fitness centre and a breezy balcony, minutes from Tampa's downtown and waterfront."),
                new PropertySeed("545 Tracey Drive", "charlotte", "house", "sale", "465000", 3, 2, 2, 1980, 1999, "Price drop", false, false,
                        List.of("parking", "garden", "central-heating", "laundry-room", "pets-allow", "wifi"),
                        List.of("/images/properties/prop-15.jpg", "/images/properties/prop-25.jpg", "/images/properties/prop-17.jpg", "/images/properties/prop-22.jpg"),
                        "fernkuhlman", 35.2380, -80.8290,
                        "Comfortable three-bedroom home on a quiet Charlotte street with a big garden, a cozy fireplace-style living room and plenty of storage."),
                new PropertySeed("2318 Camryns Crossing", "portland", "villa", "sale", "725000", 4, 3, 2, 3020, 2011, "New", false, true,
                        List.of("garden", "parking", "central-heating", "wifi", "security", "laundry-room"),
                        List.of("/images/properties/prop-16.jpg", "/images/properties/prop-27.jpg", "/images/properties/prop-15.jpg", "/images/properties/prop-28.jpg"),
                        "zmarvin", 45.5270, -122.6910,
                        "Light, airy villa set against the greenery of Portland, with a flexible family room, a landscaped garden and a covered patio ready for year-round use."),
                new PropertySeed("1025 West 19th Street", "toronto", "apartment", "rent", "2900", 2, 2, 1, 1180, 2020, "New", false, false,
                        List.of("wifi", "parking", "balcony", "fitness-center", "security", "air-conditioning", "laundry-room"),
                        List.of("/images/properties/prop-17.jpg", "/images/properties/prop-23.jpg", "/images/properties/prop-11.jpg", "/images/properties/prop-13.jpg"),
                        "floyd10", 43.6410, -79.3960,
                        "Polished downtown Toronto apartment with two bedrooms, a bright corner balcony and building perks that make city living effortless.")
        );

        LocalDateTime now = LocalDateTime.now();
        int index = 0;
        for (PropertySeed seed : seeds) {
            City city = cityRepository.findBySlug(seed.city()).orElseThrow();
            String location = city.getName() + (city.getState() != null ? ", " + city.getState().getAbbreviation() : "");
            String featurePhrases = seed.features().stream()
                    .map(this::featurePhrase)
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("thoughtful finishes");

            String content = seed.description()
                    + "\n\nInside, the " + seed.beds() + "-bedroom " + categories.get(seed.category()).getName().toLowerCase(Locale.ROOT)
                    + " offers " + String.format("%,d", seed.square()) + " sq ft of well-planned living space, built in " + seed.year()
                    + ". Highlights include " + featurePhrases + "."
                    + "\n\nThe neighbourhood puts everyday essentials within easy reach — schools, parks, cafés and commuter routes are all just minutes away. Whether you are buying a first home, upsizing or looking for a smart rental, this " + city.getName() + " address is ready to view this week.";

            String space = "Thoughtfully laid out across " + seed.floors() + (seed.floors() == 1 ? " level" : " levels")
                    + ", the home balances open-plan living with quiet private rooms. The " + seed.beds()
                    + " bedrooms are generously sized, and " + seed.baths() + " bathrooms mean no morning queues."
                    + "\n\nEvery room is finished in warm, neutral tones, with plenty of natural light and practical storage throughout. With " + featurePhrases + ", it is ready for you to move straight in and make it your own.";

            Property property = Property.builder()
                    .name(seed.name())
                    .slug(com.oaktree.estate.common.SlugUtils.slugify(seed.name()))
                    .description(seed.description())
                    .content(content)
                    .space(space)
                    .location(location)
                    .address(seed.name() + ", " + city.getName() + ", " + city.getState().getAbbreviation())
                    .price(new BigDecimal(seed.price()))
                    .period(types.get(seed.type()).getCode().equals("rent") ? "month" : null)
                    .unit("sq ft")
                    .bedrooms(seed.beds())
                    .bathrooms(seed.baths())
                    .floors(seed.floors())
                    .square(seed.square())
                    .yearBuilt(seed.year())
                    .latitude(BigDecimal.valueOf(seed.lat()))
                    .longitude(BigDecimal.valueOf(seed.lng()))
                    .label(seed.label())
                    .featured(seed.featured())
                    .canInvest(seed.canInvest())
                    .published(true)
                    .moderation("approved")
                    .rating(BigDecimal.ZERO)
                    .reviewCount(0)
                    .viewCount(40 + (index * 37) % 900)
                    .images(new ArrayList<>(seed.images()))
                    .city(city)
                    .state(city.getState())
                    .country(city.getCountry() != null ? city.getCountry()
                            : (city.getState() != null ? city.getState().getCountry() : null))
                    .category(categories.get(seed.category()))
                    .type(types.get(seed.type()))
                    .author(agents.get(seed.agent()))
                    .features(new LinkedHashSet<>(seed.features().stream().map(features::get).filter(Objects::nonNull).toList()))
                    .build();
            property.setCreatedAt(now.minusDays(index));
            property.setUpdatedAt(now.minusDays(index));
            propertyRepository.save(property);
            index++;
        }
    }

    private String featurePhrase(String slug) {
        return switch (slug) {
            case "wifi" -> "high-speed Wi-Fi";
            case "parking" -> "secure parking";
            case "swimming-pool" -> "a swimming pool";
            case "balcony" -> "a private balcony";
            case "garden" -> "a landscaped garden";
            case "security" -> "24/7 security";
            case "fitness-center" -> "a fitness centre";
            case "air-conditioning" -> "air conditioning";
            case "central-heating" -> "central heating";
            case "laundry-room" -> "a laundry room";
            case "pets-allow" -> "pet-friendly policies";
            case "spa-massage" -> "a spa and massage suite";
            default -> slug;
        };
    }

    private void seedReviews(List<Account> reviewers) {
        String[] high = {
                "The listing was accurate, the viewing was well organised and every question was answered the same day. We felt looked after from start to finish.",
                "Beautifully presented home and a genuinely helpful agent. The whole process felt calm, clear and well managed.",
                "Exactly as described — bright, well kept and in a great spot. The team made arranging a second viewing effortless.",
                "We compared a few homes in the area and this one stood out for its finish and location. Communication throughout was excellent."
        };
        String[] good = {
                "Great location and a well-presented home. The process was smooth and the agent was quick to respond to our questions.",
                "Plenty of space and a sensible layout. A couple of small things needed touching up, but nothing that worried us.",
                "Good value for the area and easy to reach the agent. We would happily recommend booking a viewing."
        };

        List<Property> properties = propertyRepository.findAll();
        int index = 0;
        for (Property property : properties) {
            int count = 1 + (index % 3);
            for (int j = 0; j < count; j++) {
                Account reviewer = reviewers.get((index + j) % reviewers.size());
                int star = ((index + j) % 5 == 0) ? 4 : 5;
                String content = star == 5
                        ? high[(index + j) % high.length]
                        : good[(index + j) % good.length];
                Review review = Review.builder()
                        .account(reviewer)
                        .property(property)
                        .star(star)
                        .service(star)
                        .valueRating(star)
                        .location(star)
                        .cleanliness(star)
                        .content(content)
                        .build();
                review.setCreatedAt(LocalDateTime.now().minusDays(index * 2L + j + 1L));
                reviewRepository.save(review);
            }
            index++;
        }

        for (Property property : properties) {
            Double avg = reviewRepository.averageStar(property.getId());
            property.setRating(BigDecimal.valueOf(avg == null ? 0 : avg).setScale(1, RoundingMode.HALF_UP));
            property.setReviewCount((int) reviewRepository.countByPropertyId(property.getId()));
            propertyRepository.save(property);
        }
    }
}
