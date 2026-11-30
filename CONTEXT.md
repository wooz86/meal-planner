# Meal planner

A household's dinner planning: which recipes are cooked on which days, steered by when the children live at home, and what needs to be bought for it.

## Language

The glossary is the source of truth for what each term means. Use these names in code, specs and issues.

### Recipes

**Recipe**:
A reusable description of a dish, with ingredients, instructions, time and serving count.
_Avoid_: Dish, meal (when the recipe itself is meant)

**Main course**:
A recipe tagged as a dinner dish. Only main courses can be chosen for a weekly menu. The library also holds other recipes, such as desserts, bread and sauces.
_Avoid_: Dinner recipe

**Category**:
A main course's main protein, and exactly one of: meat, chicken, fish, vegetarian.
_Avoid_: Type, kind

**Child-friendly**:
A tag on a main course saying the children eat it. Child days choose only from child-friendly main courses.
_Avoid_: Favourite (that means an adult's favourite and does not affect the menu)

**Child favourite**:
A tag on a child-friendly main course saying the children themselves ask for it. It is stronger than child-friendly. When the menu proposes recipes for a child day, a child favourite has a higher chance of being chosen, according to the household's suggestion weights.

**Suggestion weight**:
How many times more likely a recipe with a certain tag is to be proposed. There is one weight for child favourite (child days), one for weekend food (weekend blocks) and one for *taco* (weekend blocks that start on a Friday). Each weight is a household setting, 3 by default, and weights add up when a recipe has several of the tags. No weight applies on child-free days.
_Avoid_: Favourite weight, priority

**Light**:
A tag on a recipe saying it is low-calorie food, which lets it be chosen on a child-free day. Child-free days choose only from light main courses, while child days choose from child-friendly main courses, which may also be light.
_Avoid_: Diet, healthy, low-calorie (as a term)

**Keeps**:
A tag on a main course saying the dish is still good the next day, such as a gratin or a stew. Only recipes that keep can be in a batch that covers more than one day.
_Avoid_: Reheatable, lunchbox-friendly

**Weekend food**:
A tag on a main course saying it is a bit nicer and suits a weekend with the children. It gives the recipe a higher weight when the menu proposes recipes for a weekend block.
_Avoid_: Party food, Friday treat

**Emergency meal**:
A recipe tagged as always cookable from what is normally at home, used when the plan falls apart.
_Avoid_: Backup recipe, fallback dish

**Tag**:
A label on a recipe, such as light, child-friendly, keeps, child favourite, weekend food, emergency meal, or a free label such as *taco* or *pasta*. A recipe can have several tags.
_Avoid_: Label, flag

**Serving count**:
How many people a recipe feeds as written.

### Household

**Household**:
Those who eat dinner at home: one adult and two children. The children live there according to the household schedule.

**Eaters**:
How many eat dinner on a given menu day. The number follows from the day type (3 on a child day, 1 on a child-free day) and can be changed for a single day.

### Schedule

**Household schedule**:
The household's rule for which days the children eat dinner at home. It consists of one or more custody patterns and of overrides.
_Avoid_: Child week, custody week

**Custody pattern**:
A repeating sequence of blocks of alternating day type, such as 2-2-3, 5-2-5-2 or 7-7, with a start date and a shopping rule. A given date follows the latest pattern that has taken effect.
_Avoid_: Child schedule, alternating schedule

**Child day**:
A day on which, according to the household schedule, the children eat dinner at home. Dinner decides, not where the children sleep, so a handover day follows the same rule.

**Child-free day**:
A day on which, according to the household schedule, the children do not eat dinner at home. Unless something else has been chosen, it gets the day decision Recipe, with a light recipe in a batch that covers several days.

**Child-day block**:
Consecutive child days within a weekly menu. A child-day block is cooked as exactly one batch.
_Avoid_: Child period, kids' weekend

**Weekend block**:
A child-day block that includes a Saturday or Sunday. If the weekly menu has a children's choice, it goes in the weekend block. If a weekend block that starts on a Friday gets *taco*, the taco batch covers only the Friday and the rest of the block becomes leftovers days. Taco then does not need to be tagged keeps.
_Avoid_: Kids' weekend

**Weekday block**:
A child-day block that is not a weekend block. If the weekly menu needs a fish batch for the children, it goes in a weekday block when there is one.

**Preschool lunch**:
The category the preschool serves for lunch on a given weekday, following a fixed schedule per weekday. A weekday on which the preschool may serve several categories has no preschool lunch and does not affect dinner. A child-day block's batch must not have the same category as the preschool lunch on any of the block's days, and preschool fish counts towards the children's category target for fish.
_Avoid_: School lunch, preschool menu (when a single day's lunch is meant)

**Preschool-free day**:
A weekday marked as one on which the children do not eat lunch at preschool, such as a holiday or a day home with a sick child. The preschool lunch does not apply that day.

**Override**:
A manual decision on the day type of a single day. It wins over the custody pattern, for example during holidays or swaps.

### Planning

**Weekly menu**:
The plan for the menu days from one shopping day up to and including the day before the next shopping day. Its length can vary. Under 2-2-3 it alternates between 8 and 6 days.
_Avoid_: Meal plan, plan

**Proposal**:
A weekly menu that has not been accepted yet and that can be regenerated and changed freely. A change to the household schedule within its period (an override, a preschool-free day or a moved shopping day) replaces it with a new proposal, so swaps are kept only by accepting first.
_Avoid_: Draft

**Accepted menu**:
A weekly menu the household has settled on but not yet shopped for. It is accepted with a button and can no longer be regenerated as a whole. A change to the household schedule within its period touches only the days it changes: such a day leaves its batch and gets a new suggestion, as with a swap, and a moved shopping day makes the period shorter or longer. Its shopping list is the one that is ticked and exported. Accepted and shopped menus count in the history.
_Avoid_: Locked menu, final menu

**Shopped menu**:
A weekly menu whose food has been bought. It becomes shopped with a button, or otherwise automatically the day after its shopping day, even if it was still a proposal. It is only adjusted day by day. The one schedule change it allows is turning a child day into a child-free day: that day keeps its dinner and only the number of eaters drops, so its batch may then cover days of different day types. Every other schedule change within its period is rejected.
_Avoid_: Done menu, bought menu

**Cooldown**:
The block that stops the menu from proposing a recipe that was in the previous accepted menu. The cooldown applies only to proposals: a recipe a person picks, the parent or the children, can always be chosen. What counts is the menu as it was when its period ended, so a recipe that was swapped out gets no cooldown. If no other recipe fits, the cooldown gives way, and the menu shows that the recipe is repeated. Constraints are relaxed in the order category targets, then cooldown. Light and child-friendly are never relaxed.
_Avoid_: Blackout period

**Category target**:
The wished-for number of batches per category in a weekly menu, such as at least one fish or at most one meat. A target is aimed for but never a requirement. Child days and child-free days have separate category targets. For child days the target is exactly one fish per weekly menu, and preschool fish on the menu's child days counts. If the preschool already gives fish, the menu has no fish batch for the children.
_Avoid_: Distribution, quota

**Shopping day**:
The day the household does its big shop and a new weekly menu starts. It is set by the shopping rule of the custody pattern that applies, and can be moved by hand for a single week.
_Avoid_: Grocery day

**Shopping rule**:
The part of a custody pattern that gives a preferred weekday for the big shop and a fallback day, used when the preferred day is a child day. For 2-2-3 it is Sunday with Monday as the fallback.

**Menu day**:
A day of the weekly menu with exactly one day decision.

**Day decision**:
What applies to dinner on a menu day, and exactly one of: Recipe, Leftovers day or No dinner. Children's choice and emergency meal describe how the recipe was chosen and are not day decisions of their own.

**Batch**:
One cooking of a recipe, in an amount that covers one or more menu days. A recipe is in at most one batch per weekly menu. A batch can cover more than one day only if the recipe keeps. Menu days with the day decision Recipe belong to a batch, and the shopping list is computed per batch. A batch covers only menu days of the same day type (except after a child day of a shopped menu is turned into a child-free day) and lies entirely within one weekly menu. It is cooked on its first menu day, called the cooking day. If one day of the batch is swapped, only that day leaves the batch, and if the cooking day is swapped, the cooking moves to the next day of the batch.
_Avoid_: Lunchbox, double batch (when a batch for several days is meant)

**Cooking day**:
The first menu day of a batch, when the dish is cooked.

**Leftovers day**:
A day decision without a recipe, when the household eats what is already at home in the fridge and freezer. It can apply to both a child day and a child-free day.
_Avoid_: Leftovers, fridge clean-out day

**Spare portions**:
Cooked portions a batch has over because fewer people ate than it was bought for, such as when a child day of a shopped menu becomes a child-free day. The batch is still cooked in full. The menu suggests a later day to eat them, within how long the dish keeps, and the household confirms or picks another day, which then becomes a leftovers day.
_Avoid_: Surplus, extra food

**Carried-over recipe**:
A recipe whose dinner was bumped by a leftovers day in a shopped menu, so its groceries are already at home. It goes early into the next weekly menu, and its lines on that menu's shopping list start ticked.
_Avoid_: Postponed dinner, moved recipe

**No dinner**:
A day decision meaning that no dinner is needed at home, for example because the household eats out.
_Avoid_: Skip, skipped day

**Children's choice**:
The child-day block in a weekly menu where the children decide the recipe. It is made only in weekly menus with at least two child-day blocks. It goes in the weekend block if there is one, and never in the block that has the week's fish batch. The menu proposes a child-friendly recipe without cooldown and takes the suggestion weights into account. The children can together choose another one, even one under cooldown. The children are not modelled as individual people.

### Shopping

**Item**:
What you buy in the shop, such as onions or crushed tomatoes. Items have a register of their own, and every ingredient of a recipe points at an item.
_Avoid_: Product, article


**Ingredient**:
A line of a recipe: an item with quantity and unit, and an optional note such as "chopped".

**Shopping list**:
The ingredients the weekly menu's batches need, merged per item (amounts in different kinds of unit, such as pieces and grams, are kept apart) and shared by the household. It is prepared at home and then exported to the app used in the shop (Apple Reminders or a grocery chain's app); it is never used to shop from. The list always follows the menu as it is now: a line the menu no longer needs leaves the list, and if it comes back it is still ticked. An emergency meal never adds anything to the list.

**Ticked line**:
A line on the shopping list that the household already has at home, so it is left out when the list is exported. Ticking never means "bought".
_Avoid_: Checked off, done, bought
_Avoid_: Grocery list

**Staples list**:
The household's fixed staples, such as milk, bread and eggs, to be topped up on every shopping trip. They show as a group of their own on the shopping list and are never merged with the recipes' ingredients.
_Avoid_: Default list

## Out of scope

- **Freezer inventory**: portions and dates in the freezer are not modelled (decided 2026-11-28).
- **Themes**: the menu has no themes per weekday. With one batch per child-day block, the children's batches are already decided by the fish target and the children's choice (decided 2026-11-29).
