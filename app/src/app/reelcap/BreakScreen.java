package app.reelcap;

import android.content.Context;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

/** The full-screen covers the watcher puts over Instagram / YouTube. */
final class BreakScreen {
  static final int MATH_QUESTIONS = 5, WORD_QUESTIONS = 3, QUESTIONS = MATH_QUESTIONS + WORD_QUESTIONS;
  // 5 or 6 letters only: with 7, sliding past a letter in the ring would pick it up by mistake (see Wheel.hit).
  static final String[][] WORDS = {
      {"orange", "A citrus fruit, also a color"}, {"window", "You look through it to see outside"},
      {"pencil", "You write or draw with it"}, {"school", "Where children go to learn"},
      {"bottle", "Holds water or juice"}, {"hammer", "A tool for hitting nails"},
      {"jacket", "You wear it when it's cold"}, {"purple", "A color, mix of red and blue"},
      {"rocket", "Flies up into space"}, {"candle", "You light it for light, or on a cake"},
      {"bridge", "Crosses a river or road"}, {"monkey", "A climbing animal that loves bananas"},
      {"pillow", "You rest your head on it"}, {"guitar", "A musical instrument with strings"},
      {"basket", "You carry fruits or clothes in it"}, {"ladder", "You climb it to reach high places"},
      {"sunset", "The sky turns orange at the end of the day"}, {"flower", "It blooms on a plant and smells nice"},
      {"banana", "A long yellow fruit you peel"}, {"carrot", "An orange vegetable rabbits love"},
      {"potato", "Chips and fries are made from it"}, {"tomato", "Red, and used to make ketchup"},
      {"cherry", "A small red fruit, often on top of a cake"}, {"mango", "The king of fruits, eaten in summer"},
      {"onion", "Cutting it makes you cry"}, {"pepper", "Black powder kept next to the salt"},
      {"butter", "You spread it on toast"}, {"cheese", "Made from milk, and goes on pizza"},
      {"pizza", "A round Italian food cut into slices"}, {"noodle", "One long string of Maggi"},
      {"salad", "Raw vegetables mixed in a bowl"}, {"coffee", "A hot drink that wakes you up"},
      {"juice", "A drink squeezed from fruit"}, {"sugar", "It makes your tea sweet"},
      {"honey", "Bees make it"}, {"cookie", "A sweet, crunchy biscuit"},
      {"water", "You drink it when you're thirsty"}, {"dinner", "The meal you eat at night"},
      {"rabbit", "An animal with long ears that hops"}, {"kitten", "A baby cat"},
      {"tiger", "A big cat with stripes"}, {"zebra", "Looks like a horse with black and white stripes"},
      {"turtle", "A slow animal with a shell"}, {"spider", "It has eight legs and makes a web"},
      {"lizard", "A small reptile that climbs walls"}, {"whale", "The biggest animal in the sea"},
      {"dragon", "A story creature that breathes fire"}, {"doctor", "You visit one when you are sick"},
      {"police", "They catch thieves"}, {"farmer", "Grows crops in a field"},
      {"pirate", "A robber at sea with an eye patch"}, {"family", "Your parents, brothers and sisters"},
      {"mother", "Another word for mum"}, {"uncle", "Your father's brother"},
      {"thumb", "The short, thick finger"}, {"muscle", "It grows when you lift weights"},
      {"summer", "The hottest season"}, {"winter", "The coldest season"},
      {"yellow", "The color of the sun in drawings"}, {"circle", "A perfectly round shape"},
      {"number", "Seven is one, and so is ten"}, {"planet", "Earth is one, and so is Mars"},
      {"island", "Land with water all around it"}, {"jungle", "A thick forest full of wild animals"},
      {"river", "Water that flows to the sea"}, {"castle", "A king lives in this big stone building"},
      {"temple", "A place where people go to pray"}, {"hotel", "You stay here on a holiday"},
      {"office", "Many people go here to work"}, {"market", "A place to buy fruits and vegetables"},
      {"museum", "A place that shows very old things"}, {"tunnel", "A road that goes through a hill"},
      {"train", "It runs on rails"}, {"engine", "The part that makes a car move"},
      {"helmet", "It protects your head on a bike"}, {"flight", "A trip in an airplane"},
      {"ticket", "You need one to enter a cinema"}, {"wallet", "You keep your money in it"},
      {"money", "You pay for things with it"}, {"pocket", "A small bag sewn into your pants"},
      {"button", "You push it through a hole to close a shirt"}, {"towel", "You dry yourself with it after a bath"},
      {"mirror", "You see your own face in it"}, {"needle", "Thin and sharp, used for sewing"},
      {"knife", "You cut vegetables with it"}, {"camera", "It takes photos"},
      {"laptop", "A computer you can fold and carry"}, {"phone", "You call people with it"},
      {"watch", "You wear it on your wrist to see the time"}, {"wheel", "A car has four, a bike has two"},
      {"magnet", "It pulls iron things towards it"}, {"piano", "A musical instrument with black and white keys"},
      {"violin", "A musical instrument played with a bow"}, {"puzzle", "A picture cut into pieces that you join"},
      {"movie", "You watch it in a cinema"}, {"paper", "You write on it, and it's made from trees"},
      {"apple", "A red or green fruit that keeps the doctor away"},
      {"grapes", "Small round fruits that grow in a bunch"},
      {"lemon", "A yellow fruit that tastes very sour"},
      {"papaya", "A big orange fruit full of black seeds"},
      {"guava", "A green fruit, often pink inside, eaten with salt"},
      {"peach", "A soft, fuzzy fruit with one big stone"},
      {"garlic", "It has cloves and a strong smell, and keeps vampires away"},
      {"ginger", "A spicy root added to tea"},
      {"radish", "A white or red root with a sharp taste"},
      {"celery", "A crunchy green stalk used in soup"},
      {"bread", "Slices of it make a sandwich"},
      {"burger", "A round bun with a patty inside"},
      {"pastry", "A small sweet cake from the bakery"},
      {"toffee", "A sticky brown sweet"},
      {"candy", "A sweet that comes in a wrapper"},
      {"cereal", "You eat it with cold milk in the morning"},
      {"omelet", "Beaten eggs fried flat in a pan"},
      {"paneer", "Indian cottage cheese"},
      {"samosa", "A fried triangle filled with potato"},
      {"curry", "A spicy Indian dish with gravy"},
      {"masala", "A mix of Indian spices"},
      {"yogurt", "Thick, sour food made from milk"},
      {"cream", "The thick, rich part of milk"},
      {"pickle", "Very sour or spicy, kept in a jar"},
      {"almond", "A brown nut said to be good for memory"},
      {"cashew", "A curved white nut"},
      {"peanut", "A nut that grows underground"},
      {"walnut", "A nut that looks like a small brain"},
      {"raisin", "A dried grape"},
      {"wheat", "The grain used to make chapati flour"},
      {"lunch", "The meal you eat in the afternoon"},
      {"snack", "A little food between meals"},
      {"plate", "You put your food on it"},
      {"spoon", "You eat soup with it"},
      {"kettle", "You boil water for tea in it"},
      {"cooker", "It whistles in the kitchen"},
      {"fridge", "It keeps food cold"},
      {"bucket", "You fill it with water for a bath"},
      {"broom", "You sweep the floor with it"},
      {"carpet", "A thick, soft cover for the floor"},
      {"chair", "You sit on it"},
      {"table", "You eat or study at it"},
      {"drawer", "You pull it out to get your socks"},
      {"closet", "You hang your clothes inside it"},
      {"shelf", "Books stand on it"},
      {"clock", "It hangs on the wall and ticks"},
      {"switch", "You press it to turn on a light"},
      {"socket", "You put a plug into it"},
      {"garden", "Plants and flowers grow here, next to a house"},
      {"garage", "You park your car inside it"},
      {"toilet", "You flush it"},
      {"shower", "It rains on you in the bathroom"},
      {"stairs", "You climb these to go up a floor"},
      {"floor", "You walk on it inside a house"},
      {"hanger", "It holds a shirt in the cupboard"},
      {"torch", "A small light you hold in the dark"},
      {"remote", "You change TV channels with it"},
      {"screen", "The part of a phone that you look at"},
      {"tablet", "Bigger than a phone, or a medicine you swallow"},
      {"mouse", "A small animal, or you click with it"},
      {"folder", "You keep computer files in it"},
      {"robot", "A machine that can move and work by itself"},
      {"rubber", "It rubs out pencil marks"},
      {"eraser", "It removes pencil marks"},
      {"ruler", "You draw straight lines with it"},
      {"crayon", "A wax stick for coloring"},
      {"marker", "A thick pen for writing on a whiteboard"},
      {"chalk", "A teacher writes on a blackboard with it"},
      {"letter", "You post it, or A is the first one"},
      {"stamp", "You stick it on an envelope"},
      {"lesson", "A teacher teaches you one"},
      {"pupil", "A student, or the black dot in your eye"},
      {"class", "A group of students taught together"},
      {"degree", "You get it after college, or it measures heat"},
      {"story", "It starts with \"once upon a time\""},
      {"novel", "A long book about made-up people"},
      {"comic", "A book told with drawings and speech bubbles"},
      {"author", "A person who writes books"},
      {"artist", "A person who paints or draws"},
      {"singer", "A person who makes music with their voice"},
      {"dancer", "A person who moves to music"},
      {"actor", "A person who plays a role in a film"},
      {"driver", "A person who controls a car"},
      {"pilot", "A person who flies a plane"},
      {"sailor", "A person who works on a ship"},
      {"nurse", "Helps the doctor look after patients"},
      {"tailor", "A person who stitches clothes"},
      {"barber", "A person who cuts hair"},
      {"baker", "A person who makes bread and cakes"},
      {"waiter", "Brings your food in a restaurant"},
      {"lawyer", "Speaks for you in court"},
      {"judge", "Decides who is right in court"},
      {"hunter", "A person who chases wild animals"},
      {"thief", "A person who steals things"},
      {"prince", "The son of a king"},
      {"queen", "The wife of a king"},
      {"knight", "A soldier in armor on a horse"},
      {"wizard", "Harry Potter is one"},
      {"ghost", "A white spirit that says boo"},
      {"witch", "She flies on a broomstick"},
      {"fairy", "A tiny magical person with wings"},
      {"giant", "A huge person in stories"},
      {"genie", "He comes out of a lamp and grants wishes"},
      {"angel", "A kind spirit with wings and a halo"},
      {"clown", "He has a red nose and makes people laugh"},
      {"father", "Another word for dad"},
      {"sister", "A girl who has the same parents as you"},
      {"cousin", "Your uncle's or aunt's child"},
      {"friend", "A person you like and trust"},
      {"guest", "A person who visits your home"},
      {"child", "A young boy or girl"},
      {"adult", "A person who is all grown up"},
      {"finger", "You have ten of these on your hands"},
      {"elbow", "Your arm bends here"},
      {"wrist", "The joint between your hand and arm"},
      {"ankle", "The joint between your foot and leg"},
      {"throat", "It hurts when you have a cough"},
      {"tongue", "You taste food with it"},
      {"mouth", "You open it to speak or eat"},
      {"tooth", "You brush each one every morning"},
      {"cheek", "The soft side of your face"},
      {"heart", "It pumps your blood"},
      {"brain", "You think with it"},
      {"blood", "Red liquid inside your body"},
      {"skull", "The bones of your head"},
      {"lungs", "You breathe with these two"},
      {"kidney", "One of two organs that clean your blood"},
      {"nerve", "It carries signals to the brain"},
      {"shirt", "You wear it on your chest, with a collar"},
      {"shoes", "You tie the laces on these"},
      {"sandal", "Open footwear for summer"},
      {"jeans", "Blue denim pants"},
      {"skirt", "It hangs from the waist"},
      {"dress", "A one-piece outfit, like a frock"},
      {"saree", "A long cloth Indian women wrap around"},
      {"turban", "A long cloth wrapped around the head"},
      {"gloves", "You wear them on your hands"},
      {"scarf", "You wrap it around your neck in winter"},
      {"collar", "The part of a shirt around your neck"},
      {"sleeve", "The part of a shirt that covers your arm"},
      {"zipper", "It closes a bag with little metal teeth"},
      {"purse", "A small bag for carrying cash"},
      {"anklet", "Jewelry worn just above the foot"},
      {"bangle", "A round ornament worn on the arm"},
      {"crown", "A king wears it on his head"},
      {"silver", "A shiny metal, second place medal"},
      {"bronze", "The medal for third place"},
      {"copper", "The reddish metal inside electric wires"},
      {"steel", "A strong metal made from iron"},
      {"metal", "Iron and gold are kinds of this"},
      {"glass", "You can see through it, and it breaks"},
      {"cement", "Gray powder used to make buildings"},
      {"brick", "A red block used to build walls"},
      {"marble", "The Taj Mahal is made of this stone"},
      {"cotton", "A soft white plant used to make cloth"},
      {"pearl", "A round white gem found in an oyster"},
      {"camel", "The ship of the desert, with a hump"},
      {"horse", "You ride it, and it gallops"},
      {"donkey", "It carries loads and brays"},
      {"sheep", "It gives us wool"},
      {"puppy", "A baby dog"},
      {"panda", "A black and white bear that eats bamboo"},
      {"jaguar", "A spotted big cat, also a car brand"},
      {"hyena", "A wild animal that seems to laugh"},
      {"koala", "An Australian animal that sleeps in gum trees"},
      {"hippo", "A huge river animal with a wide mouth"},
      {"rhino", "A thick-skinned animal with a horn on its nose"},
      {"otter", "A playful river animal that floats on its back"},
      {"beaver", "It builds dams with its teeth"},
      {"badger", "A black and white animal that digs burrows"},
      {"ferret", "A long, thin pet like a weasel"},
      {"parrot", "A green bird that copies your words"},
      {"pigeon", "A gray city bird that once carried messages"},
      {"eagle", "A big hunting bird with sharp eyes"},
      {"falcon", "The fastest bird when it dives"},
      {"turkey", "A large bird, also a country"},
      {"goose", "A big white bird that honks"},
      {"robin", "A small bird with a red chest"},
      {"crane", "A tall bird, or a machine that lifts things"},
      {"cuckoo", "A bird that calls its own name"},
      {"snake", "A long animal with no legs that hisses"},
      {"python", "A huge snake, also a coding language"},
      {"cobra", "A snake that spreads its hood"},
      {"shark", "A dangerous fish with a fin on top"},
      {"salmon", "A pink fish that swims up rivers"},
      {"shrimp", "A tiny, curled sea animal"},
      {"squid", "A sea animal that squirts ink"},
      {"oyster", "A pearl grows inside it"},
      {"insect", "An ant is one, and so is a beetle"},
      {"beetle", "A bug with a hard, shiny shell"},
      {"locust", "A bug that flies in swarms and eats crops"},
      {"snail", "A slow animal that carries its house"},
      {"forest", "A place full of trees"},
      {"desert", "A hot, sandy place with little rain"},
      {"valley", "The low land between two hills"},
      {"ocean", "A very big sea"},
      {"beach", "Sand and waves are found here"},
      {"canal", "A man-made river"},
      {"stream", "A small, narrow river"},
      {"cloud", "It is white, floats in the sky and brings rain"},
      {"storm", "Heavy rain with strong wind"},
      {"breeze", "A soft, light wind"},
      {"autumn", "The season when leaves fall"},
      {"spring", "The season after winter"},
      {"season", "Summer is one of these"},
      {"sunny", "Weather with a bright sky and no rain"},
      {"rainy", "You need an umbrella in this weather"},
      {"frost", "Thin ice on the grass on a cold morning"},
      {"meadow", "A field of grass and wild flowers"},
      {"branch", "The arm of a tree"},
      {"bamboo", "A tall, hollow plant that pandas eat"},
      {"cactus", "A desert plant with spines"},
      {"tulip", "A cup-shaped flower from Holland"},
      {"lotus", "India's national flower, grows in ponds"},
      {"orchid", "A fancy flower, often purple"},
      {"grass", "Green, covers the ground, and cows eat it"},
      {"saturn", "The planet with big rings"},
      {"venus", "The hottest planet"},
      {"comet", "A ball of ice in space with a long tail"},
      {"galaxy", "The Milky Way is one"},
      {"orbit", "The path of a moon around a planet"},
      {"space", "Astronauts travel there"},
      {"month", "There are twelve in a year"},
      {"minute", "Sixty seconds"},
      {"second", "A tiny bit of time, or after first"},
      {"decade", "Ten years"},
      {"monday", "The first day of the work week"},
      {"friday", "The last school day before the weekend"},
      {"sunday", "The day most people rest"},
      {"march", "The third month of the year"},
      {"april", "The fourth month of the year"},
      {"august", "India became free in this month"},
      {"today", "This very day"},
      {"night", "The time when it is dark"},
      {"eleven", "The number of players in a cricket team"},
      {"twelve", "The number of eggs in a dozen"},
      {"twenty", "Two times ten"},
      {"thirty", "Half of sixty"},
      {"seven", "The number of days in a week"},
      {"eight", "The number of legs on an octopus"},
      {"three", "The number of sides on a triangle"},
      {"double", "Two times as much"},
      {"square", "A shape with four equal sides"},
      {"arrow", "You shoot it from a bow"},
      {"white", "The color of snow"},
      {"black", "The color of coal"},
      {"brown", "The color of chocolate"},
      {"green", "The color of leaves"},
      {"violet", "The last color of the rainbow"},
      {"indigo", "The dark blue in a rainbow"},
      {"golden", "The color of a first place medal"},
      {"cycle", "It has two wheels and pedals"},
      {"truck", "It carries heavy goods on the road"},
      {"plane", "It flies people to other countries"},
      {"ferry", "A boat that carries people across water"},
      {"yacht", "A rich person's boat"},
      {"anchor", "It stops a ship from floating away"},
      {"subway", "A train that runs under the city"},
      {"petrol", "You fill it in a car's tank"},
      {"pedal", "You push it with your foot on a bicycle"},
      {"signal", "Red means stop on this"},
      {"street", "A road with houses on both sides"},
      {"corner", "Where two walls meet"},
      {"prison", "Criminals are locked up here"},
      {"church", "Christians pray here on Sundays"},
      {"mosque", "Muslims pray here"},
      {"palace", "A royal family lives here"},
      {"clinic", "A small place to see a doctor"},
      {"bakery", "A shop that sells bread and cakes"},
      {"cinema", "A place to watch films on a big screen"},
      {"circus", "A tent show with acrobats and jokers"},
      {"casino", "People gamble here"},
      {"hostel", "Students live here away from home"},
      {"tower", "The Eiffel is one, in Paris"},
      {"statue", "A stone figure of a person"},
      {"flute", "A long instrument that Krishna plays"},
      {"drums", "You hit these with sticks to make music"},
      {"tabla", "A pair of Indian hand drums"},
      {"sitar", "A long Indian instrument with many strings"},
      {"melody", "The tune of a song"},
      {"dance", "You move your body to music"},
      {"soccer", "The American name for football"},
      {"tennis", "Played with a racket and a yellow ball"},
      {"hockey", "Played with a curved stick"},
      {"boxing", "A sport where two people punch"},
      {"rugby", "Played with an oval ball"},
      {"racket", "You hit a shuttlecock with it"},
      {"wicket", "A bowler tries to hit this"},
      {"umpire", "He raises his finger to say \"out\""},
      {"runner", "A person in a race"},
      {"trophy", "A shiny cup given to the winner"},
      {"medal", "You wear it around your neck after winning"},
      {"winner", "The person who comes first"},
      {"chess", "A board game with a king and pawns"},
      {"carrom", "A board game where you flick coins into pockets"},
      {"cards", "A pack has fifty-two of these"},
      {"kites", "People fly these on strings"},
      {"prize", "You get one for winning"},
      {"party", "Cake, music and friends on a birthday"},
      {"diwali", "The festival of lights"},
      {"easter", "The festival with eggs and bunnies"},
      {"picnic", "A meal outdoors on a blanket"},
      {"travel", "To go from place to place"},
      {"hiking", "A long walk in the hills"},
      {"photo", "A picture taken on a phone"},
      {"video", "A moving picture"},
      {"radio", "You listen to songs and news on it"},
      {"laser", "A thin, strong beam of light"},
      {"prism", "It splits light into a rainbow"},
      {"shadow", "A dark shape that follows you in the sun"},
      {"mirage", "Water you think you see in the desert"},
      {"steam", "It rises from boiling water"},
      {"smoke", "It rises from a fire"},
      {"flame", "The hot, bright part of a fire"},
      {"poison", "It can kill you if you drink it"},
      {"sponge", "It soaks up water"},
      {"bubble", "A thin ball of soap and air"},
      {"powder", "Fine, dry dust, like talcum"},
      {"fever", "Your body gets hot when you have this"},
      {"cough", "A noise from a sore chest"},
      {"sneeze", "You say \"achoo\""},
      {"injury", "A wound or a broken arm"},
      {"sleep", "You do it at night in bed"},
      {"dream", "A story you see with your eyes closed"},
      {"snore", "A loud noise some people make in bed"},
      {"laugh", "You do it when you hear a joke"},
      {"smile", "You do it when a photo is taken"},
      {"secret", "Something you must not tell anyone"},
      {"riddle", "A tricky question for fun"},
      {"magic", "A trick with a wand and a rabbit in a hat"},
      {"anger", "You feel it when someone is rude to you"},
      {"brave", "Not afraid of anything"},
      {"clever", "Smart and quick to learn"},
      {"honest", "A person who never lies"},
      {"hungry", "You feel this when you need food"},
      {"sleepy", "You feel this late at night"},
      {"tired", "You feel this after a lot of work"},
      {"happy", "You feel this when you get good news"},
      {"lonely", "You feel this when nobody is with you"},
      {"strong", "Able to lift heavy things"},
      {"quick", "Very fast"},
      {"heavy", "Hard to lift"},
      {"empty", "With nothing inside"},
      {"broken", "In pieces, not working"},
      {"clean", "Not dirty"},
      {"dirty", "It needs a wash"},
      {"sweet", "The taste of sugar"},
      {"bitter", "The taste of karela"},
      {"spicy", "The taste of chili"},
      {"round", "The shape of a ball"},
      {"sharp", "It can cut you"},
      {"smooth", "Not rough"},
      {"frozen", "Turned to ice, also a film with Elsa"},
      {"hidden", "Kept where nobody can see"},
      {"borrow", "To take something and give it back later"},
      {"listen", "You do it with your ears"},
      {"follow", "To walk behind someone"},
      {"repeat", "To say or do it again"},
      {"finish", "To reach the end"},
      {"begin", "To start"},
      {"answer", "You give one to a question"},
      {"search", "To look for something"},
      {"throw", "To send a ball through the air"},
      {"catch", "To grab a ball in the air"},
      {"climb", "To go up a mountain"},
      {"build", "To make a house"},
      {"paint", "You put it on walls with a brush"},
      {"write", "You do it with a pen"},
      {"drink", "You do it with juice or water"},
      {"india", "The country with the Taj Mahal"},
      {"japan", "The country of sushi and Mount Fuji"},
      {"china", "The country with the Great Wall"},
      {"france", "The country with Paris"},
      {"brazil", "The country with the Amazon forest"},
      {"canada", "The country with a maple leaf flag"},
      {"egypt", "The country with pyramids"},
      {"london", "The city with Big Ben"},
      {"mumbai", "The city of Bollywood"},
      {"border", "The line between two countries"},
      {"globe", "A round map of the world"},
      {"nation", "Another word for country"},
      {"leader", "The person in charge of a team"},
      {"weapon", "A sword or a gun"},
      {"shield", "Captain America carries one"},
      {"sword", "A long blade used by warriors"},
      {"cannon", "A big old gun that fires iron balls"},
      {"bullet", "It comes out of a gun"},
      {"treaty", "A peace agreement between countries"},
      {"coins", "Small round metal cash"},
      {"rupee", "India's currency"},
      {"dollar", "America's currency"},
      {"salary", "You get it every month for your job"},
      {"credit", "A kind of bank card"},
      {"profit", "What a business earns after costs"},
      {"packet", "Chips are sold in one"},
      {"parcel", "The delivery person brings it to your door"},
      {"barrel", "A big round wooden container for oil or wine"},
      {"wrench", "A tool for turning nuts and bolts"},
      {"shovel", "You dig with it"},
      {"pliers", "A gripping tool that can cut wire"},
      {"drill", "It makes holes in the wall"},
      {"ladle", "A big deep spoon for serving soup"},
  };

  /** Break: 5 sums (number keypad), then 3 slide-the-letters words with hints and unlimited tries, then continue.
   *  solved[0] = questions already answered; the caller keeps it, so a break that closes and reopens carries on.
   *  No open-ended typing, so it can't be bypassed by mashing random letters. */
  static View breakView(Context c, int[] solved, Consumer<Integer> done, Runnable home) {
    LinearLayout root = column(c);
    Random rnd = new Random();
    root.addView(Ui.label(c, "Break · " + Core.store(c).breakMin() + " min watched"));
    TextView title = Ui.text(c, "Time for a short break.", 32, Ui.NUM, Ui.TEXT);
    root.addView(title, Ui.lp(-1, -2, Ui.dp(c, 6)));

    root.addView(Ui.label(c, "Quick questions"), Ui.lp(-1, -2, Ui.dp(c, 30)));
    TextView q = Ui.text(c, "", 44, Ui.NUM, Ui.TEXT);
    root.addView(q, Ui.lp(-1, -2, Ui.dp(c, 4)));
    TextView qn = Ui.text(c, "", 13, Ui.MED, Ui.MUTED);
    root.addView(qn);
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    EditText ans = field(c);
    ans.setInputType(InputType.TYPE_CLASS_NUMBER);
    ans.setTextSize(24); ans.setTypeface(Ui.NUM);
    ans.setHint("Answer");
    row.addView(ans, new LinearLayout.LayoutParams(0, -2, 1));
    TextView check = Ui.pill(c, "Check", Ui.TEXT, false);
    LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
    cl.leftMargin = Ui.dp(c, 12);
    row.addView(check, cl);
    root.addView(row, Ui.lp(-1, -2, Ui.dp(c, 10)));

    // Word puzzle: clue, letter ring, and a button that fills in the next letter. Shown after the sums.
    LinearLayout puzzle = new LinearLayout(c);
    puzzle.setOrientation(LinearLayout.VERTICAL);
    puzzle.setGravity(Gravity.CENTER_HORIZONTAL);
    puzzle.setVisibility(View.GONE);
    TextView clue = Ui.text(c, "", 17, Ui.MED, Ui.TEXT);
    puzzle.addView(clue, Ui.lp(-1, -2, Ui.dp(c, 10)));
    TextView note = Ui.text(c, "", 13, Ui.BODY, Ui.MUTED);
    puzzle.addView(note, Ui.lp(-1, -2, Ui.dp(c, 4)));
    root.addView(puzzle);

    TextView go = Ui.pill(c, "Continue watching", Ui.GREEN, true);
    root.addView(go, Ui.lp(-1, -2, Ui.dp(c, 34)));
    TextView leave = Ui.text(c, "Go home instead", 14, Ui.MED, Ui.MUTED);
    leave.setGravity(Gravity.CENTER);
    leave.setPadding(0, Ui.dp(c, 16), 0, Ui.dp(c, 16));
    leave.setOnClickListener(v -> home.run());
    root.addView(leave);

    Map<String, String> clues = new HashMap<>();
    for (String[] w : WORDS) clues.put(w[0], w[1]);
    int[] shown = new int[1];   // shown = letters given away by the Hint button
    String[] target = new String[1];
    Runnable update = () -> {
      boolean ready = solved[0] >= QUESTIONS;
      go.setEnabled(ready);
      go.animate().alpha(ready ? 1 : 0.3f).setDuration(200).start();
    };
    Wheel[] wheel = new Wheel[1];
    TextView hint = Ui.pill(c, "Hint: show a letter", Ui.AMBER, false);
    Runnable next = () -> {
      if (solved[0] >= QUESTIONS) { q.setText("All done ✓"); q.setTextColor(Ui.GREEN); qn.setText(""); row.setVisibility(View.GONE); puzzle.setVisibility(View.GONE); update.run(); return; }
      if (solved[0] < MATH_QUESTIONS) {
        int[] m = sum(rnd);
        target[0] = String.valueOf(m[0] * m[1] - m[2]);
        q.setTextSize(36);   // the longest sum must fit on one line
        q.setText(m[0] + " × " + m[1] + " − " + m[2] + " = ?");
      } else {
        if (puzzle.getVisibility() != View.VISIBLE) {   // sums finished: swap the answer box and keypad for the letters
          c.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(ans.getWindowToken(), 0);
          title.setVisibility(View.GONE);
          row.setVisibility(View.GONE);
          puzzle.setVisibility(View.VISIBLE);
        }
        String word = Core.store(c).nextWord(clues.keySet());
        target[0] = word.toUpperCase(Locale.ROOT);
        q.setTextSize(44);
        List<String> ch = Arrays.asList(target[0].split(""));
        do Collections.shuffle(ch, rnd); while (String.join("", ch).equals(target[0]));
        wheel[0].setLetters(String.join("", ch));
        shown[0] = 0;
        hint.setEnabled(true); hint.setAlpha(1);
        q.setText(slots(target[0], 0));
        clue.setText("Clue: " + clues.get(word));
        note.setText("Slide through the letters in order. Try as many times as you like.");
      }
      qn.setText("Question " + (solved[0] + 1) + " of " + QUESTIONS);
      update.run();
    };
    wheel[0] = new Wheel(c, w -> q.setText(w.isEmpty() ? slots(target[0], shown[0]) : String.join(" ", w.split(""))), w -> {
      if (w.equals(target[0])) { Core.store(c).wordDone(Core.now(c)); solved[0]++; next.run(); return; }
      q.setText(slots(target[0], shown[0]));
      if (w.length() > 1) { note.setText("Not that one. Try again, or tap Hint."); Ui.shake(q); }
    });
    puzzle.addView(wheel[0], Ui.lp(Ui.dp(c, 260), Ui.dp(c, 260), Ui.dp(c, 14)));
    hint.setOnClickListener(v -> {
      q.setText(slots(target[0], ++shown[0]));
      if (shown[0] == target[0].length()) { hint.setEnabled(false); hint.setAlpha(0.3f); }
    });
    puzzle.addView(hint, Ui.lp(-2, -2, Ui.dp(c, 14)));
    check.setOnClickListener(v -> {
      if (ans.getText().toString().trim().equals(target[0])) { solved[0]++; ans.setText(""); next.run(); }
      else { ans.setText(""); Ui.shake(ans); }
    });
    go.setOnClickListener(v -> { if (go.isEnabled()) done.accept(QUESTIONS); });
    next.run();
    View v = wrap(c, root, home);
    go.postDelayed(update, 700);   // re-dim after the entrance animation, which fades everything to full
    return v;
  }

  /** {a, b, c} for a × b − c. c stays below a × b: the number keypad has no minus sign. */
  static int[] sum(Random rnd) {
    int a = 3 + rnd.nextInt(10), b = 11 + rnd.nextInt(19);
    return new int[]{a, b, 10 + rnd.nextInt(Math.min(90, a * b - 10))};
  }

  /** "B O _ _ _ _": the first `shown` letters, blanks for the rest. */
  static String slots(String word, int shown) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < word.length(); i++) b.append(i == 0 ? "" : " ").append(i < shown ? word.charAt(i) : '_');
    return b.toString();
  }

  /** Hourly limit: nothing to do but wait. */
  static View hourView(Context c, long waitMs, Runnable home) {
    LinearLayout root = column(c);
    root.addView(Ui.label(c, "Hourly limit"));
    root.addView(Ui.text(c, Core.store(c).capMin() + " minutes this hour.", 32, Ui.NUM, Ui.TEXT), Ui.lp(-1, -2, Ui.dp(c, 6)));
    // Round UP to the next whole minute: the plain clock format drops seconds, so showing the exact target
    // could land in the current minute and look like "you can watch again" when you still can't, yet.
    long target = (System.currentTimeMillis() + waitMs) / 60_000 * 60_000 + 60_000;
    root.addView(Ui.text(c, "You can watch again at " + Core.clock(target) + ".", 18, Ui.BODY, Ui.MUTED),
        Ui.lp(-1, -2, Ui.dp(c, 14)));
    TextView go = Ui.pill(c, "Go home", Ui.TEXT, true);
    go.setOnClickListener(v -> home.run());
    root.addView(go, Ui.lp(-1, -2, Ui.dp(c, 34)));
    return wrap(c, root, home);
  }

  // ---------- pieces ----------
  static LinearLayout column(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(Ui.dp(c, 24), Ui.dp(c, 72), Ui.dp(c, 24), Ui.dp(c, 48));
    return l;
  }
  /** Scrollable, opaque, and Back goes home instead of revealing the app underneath. */
  static View wrap(Context c, LinearLayout root, Runnable home) {
    ScrollView sv = new ScrollView(c) {
      @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) { if (e.getAction() == KeyEvent.ACTION_UP) home.run(); return true; }
        return super.dispatchKeyEvent(e);
      }
    };
    sv.setBackground(Glass.backdrop());
    sv.setFillViewport(true);
    sv.addView(root);
    for (int i = 0; i < root.getChildCount(); i++) Ui.enter(root.getChildAt(i), 20L * i);
    return sv;
  }
  static EditText field(Context c) {
    EditText e = new EditText(c);
    e.setTextColor(Ui.TEXT); e.setHintTextColor(Ui.MUTED); e.setTextSize(16);
    e.setPadding(Ui.dp(c, 18), Ui.dp(c, 14), Ui.dp(c, 18), Ui.dp(c, 14));
    return Ui.glass(e, 22, 0);
  }
}
