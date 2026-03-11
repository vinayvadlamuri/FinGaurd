package com.fintech.aggregation.service;

import com.fintech.aggregation.model.enums.TransactionCategory;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import static com.fintech.aggregation.model.enums.TransactionCategory.*;

@Service
public class CategorizationService {

    private static final Map<String, TransactionCategory> MCC_MAP = Map.ofEntries(
        Map.entry("5411",GROCERIES), Map.entry("5422",GROCERIES), Map.entry("5441",GROCERIES),
        Map.entry("5451",GROCERIES), Map.entry("5462",GROCERIES), Map.entry("5499",GROCERIES),
        Map.entry("5812",DINING), Map.entry("5813",DINING), Map.entry("5814",DINING),
        Map.entry("7832",ENTERTAINMENT), Map.entry("7841",ENTERTAINMENT), Map.entry("7922",ENTERTAINMENT),
        Map.entry("7929",ENTERTAINMENT), Map.entry("7941",ENTERTAINMENT), Map.entry("5735",ENTERTAINMENT),
        Map.entry("4900",UTILITIES), Map.entry("4911",UTILITIES), Map.entry("4941",UTILITIES),
        Map.entry("4813",UTILITIES), Map.entry("4899",UTILITIES),
        Map.entry("4111",TRAVEL), Map.entry("4121",TRAVEL), Map.entry("4411",TRAVEL),
        Map.entry("4511",TRAVEL), Map.entry("7011",TRAVEL), Map.entry("7012",TRAVEL),
        Map.entry("5912",HEALTHCARE), Map.entry("8011",HEALTHCARE), Map.entry("8021",HEALTHCARE),
        Map.entry("8049",HEALTHCARE), Map.entry("8099",HEALTHCARE),
        Map.entry("5200",SHOPPING), Map.entry("5300",SHOPPING), Map.entry("5310",SHOPPING),
        Map.entry("5600",SHOPPING), Map.entry("5712",SHOPPING), Map.entry("5731",SHOPPING),
        Map.entry("5999",SHOPPING), Map.entry("5541",FUEL), Map.entry("5542",FUEL),
        Map.entry("6012",FINANCE), Map.entry("6011",FINANCE)
    );

    private static final List<Map.Entry<List<String>, TransactionCategory>> KEYWORD_MAP = List.of(
        Map.entry(List.of("walmart","kroger","whole foods","trader joe","safeway","publix","costco"), GROCERIES),
        Map.entry(List.of("mcdonald","starbucks","subway","chipotle","doordash","grubhub","pizza"), DINING),
        Map.entry(List.of("netflix","spotify","hulu","disney","apple itunes","google play","cinema"), ENTERTAINMENT),
        Map.entry(List.of("electric","water utility","at&t","verizon","comcast","internet"), UTILITIES),
        Map.entry(List.of("uber","lyft","airbnb","southwest airlines","delta","hilton","marriott","booking"), TRAVEL),
        Map.entry(List.of("pharmacy","hospital","clinic","walgreens","cvs","doctor","medical"), HEALTHCARE),
        Map.entry(List.of("best buy","home depot","ikea","nordstrom","target","amazon","etsy","ebay"), SHOPPING),
        Map.entry(List.of("shell","exxon","chevron","bp gas","fuel","gasoline"), FUEL),
        Map.entry(List.of("paypal","venmo","zelle","bank transfer","wire","direct deposit"), FINANCE)
    );

    public TransactionCategory categorize(String mcc, String merchantName, String description) {
        if (mcc != null && MCC_MAP.containsKey(mcc)) return MCC_MAP.get(mcc);
        String text = Stream.of(merchantName, description)
            .filter(Objects::nonNull).map(String::toLowerCase).collect(Collectors.joining(" "));
        if (!text.isBlank()) {
            return KEYWORD_MAP.stream()
                .filter(e -> e.getKey().stream().anyMatch(text::contains))
                .map(Map.Entry::getValue).findFirst().orElse(OTHER);
        }
        return OTHER;
    }
}
