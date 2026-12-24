# How Spotify recommends music, and what Muzik can use

Research date: 2026-12-08. Section 4 was updated on 2026-12-24, when changes 5 to 10 were built.

## Method and limits

- 18 Claude Haiku 5.5 agents gathered the material in two waves (10, then 8). The first wave found sources; the second read the full papers and posts.
- Each fact below was read by an agent on the linked page unless it is in "Unverified". The agents quoted the source for each number.
- I checked 5 numbers again myself. 2 matched (ACT-R decay and relisten share, Daily Mix wording). 3 pages did not load in a plain HTTP client, so those checks are inconclusive.
- The WebSkrap search engines returned off-topic results (Bing) or a bot challenge (DuckDuckGo). Wave two used the built-in web search to find URLs and WebSkrap to read them. PDF files were read with `curl` and `pypdf`.
- `dl.acm.org` blocked every request. Papers were read from author copies or arXiv.
- The code findings in "Muzik today" come from my own reading of `Recommendations.kt`, `Music.kt`, and `MuzikViewModel.kt`.

## 1. How Spotify's system works

Spotify does not have one algorithm. It has a pipeline of stages, and each product (Home, Discover Weekly, Daily Mix, Radio) puts rules on top of the same building blocks.

### 1.1 Signals

- Spotify builds a "taste profile" from searches, listens, skips, and saves to the library. Excluding a playlist or track gives it "less influence", not a negative weight. "Not interested" and hide give "fewer recommendations that are similar". Hide can snooze a track for 30 days. [S1]
- A stream counts after 30 seconds of play. [S2] Spotify research uses the same line as the reward: "1 if the user streamed for at least 30 seconds and 0 otherwise". [S3] Logistic Matrix Factorization also defines a listen as a stream over 30 seconds. [S4]
- Skips are frequent. On Spotify data from 2014: 24.14% of plays end within 5 seconds, 28.97% within 10 seconds, 35.05% within 30 seconds, and 48.6% before the end. Listeners skip 14.65 times per hour. Mobile skip rate is 51.1%, desktop 40.1%. [S5]
- A single skip is weak evidence. "A user may skip a song that they like because they recently heard it elsewhere." [S6] Sessions fall into four types (listener, listen-then-skip, skip-then-listen, skipper), and "skipper" sessions are 41.1% of long weekday sessions. [S7] Skips cluster at the start of a song and right after a change of musical section. [S8]
- Skip rate rises when a session moves away from the listener's usual taste. [S9]
- Saves, playlist adds, artist or album page views, and later listening are the strongest signs that a discovery worked. 74.2% of users who found a song they loved were satisfied, against 29.0% of the others. Signals work best as each user's deviation from their own 8-week average. [S10]
- Plays that the listener starts (search, library, own playlists) are "organic". Plays from personalized playlists, curated playlists, and radio are "programmed". [S11]

### 1.2 Representations

- Implicit-feedback matrix factorization: preference `p = 1 if r > 0`, confidence `c = 1 + alpha * r`, with `alpha = 40`. A log form `c = 1 + alpha * log(1 + r / epsilon)` reduces the weight of heavy users. The model can explain a pick by the past plays that contribute most to its score. [S12]
- Logistic Matrix Factorization (Spotify, 2014): the probability of a listen is a logistic function of `x_u . y_i + b_u + b_i`. On 50,000 users and 10,000 artists it reached a mean percentile rank of 8.07% with 10 factors, against 16.9% for implicit MF and 14.9% for popularity. [S4]
- Track vectors from playlists: word2vec (CBOW, negative sampling) with a playlist as the document and songs as the words. 40 dimensions, 276.5 million playlists, each with 10 to 5000 songs from at least 3 artists and 3 albums. [S13] A later production description: 80 dimensions, recomputed daily, and a user vector that is the average of the played tracks in a time window. [S14]
- Nearest-neighbour search over these vectors: Annoy, then Voyager (HNSW). [S15]
- Audio models cover songs with no listening data. A convolutional network on mel spectrograms (599 frames, 128 bins) predicts the 40 collaborative-filtering factors of a song. Collaborative filtering alone has a popularity bias and a cold-start problem. [S16]
- Human editors define candidate pools for many playlists, and the algorithm orders the pool per listener ("Algotorial", since 2017). [S17]

### 1.3 Home: candidates, then a ranking bandit

- Home has two stages: candidate generation, then ranking. Spotify's own lesson: start with a heuristic ("the most frequently played items" for Shortcuts) and add a model only when you can evaluate it. One model ran with a train/serve skew for four months before anyone saw it. [S18]
- BaRT (RecSys 2018) ranks shelves and the cards in them as a contextual bandit. [S19]
  - Reward: binary, stream or no stream of the recommended item.
  - Model: logistic regression or a factorization machine over the item, the explanation, and the user context (region, platform, genre vector, playlist-type vector).
  - Exploration: epsilon-greedy, capped at 10% in production. Items and explanations are explored separately.
  - Explanations are part of the action. Examples: "Inspired by [user]'s recent listening", "Because [user] likes [genre]", "Because it's a new release", "Because it's [day of week]", "Because it's popular".
  - The explanation changes engagement. Recent-listening and genre explanations were the strongest, and "popularity was the weakest driver of engagement".
  - Training reweights logged data by the inverse of the probability of each shown item, so the exploration traffic also serves as unbiased training data.
  - Result: "more than a 20% improvement in stream rates compared with statically ordering explanations".
- One fixed reward does not fit every kind of content. Mean stream time is 23.75 minutes overall and 43.28 minutes for sleep playlists. Rewards set per user-and-content cluster gave over 25% better expected stream rate. [S3]

### 1.4 Context and sessions

- CoSeRNN (RecSys 2020) predicts a session-level taste vector at the start of each session. A session ends after 20 minutes of inactivity. Inputs: time of day, day of week, device, stream source, time since the last session, and the played and skipped tracks of earlier sessions. Sessions in the same context (for example mornings) are more similar to each other than to the listener's other sessions. Gains were "upwards of 10% on all ranking metrics", largest in rare contexts. [S9]
- Across listeners, the day splits into five blocks (morning, afternoon, evening, night, late night) with different music. [S20] daylist builds on this: it "updates multiple times a day" from what you usually play at that time of day and day of week. [S21]

### 1.5 Long-term value

- Spotify moved from "will this be streamed now" to "will this still be played later". The 2023 model credits a recommendation with the change in long-term listening of that item ("stickiness"). A first listen of an item the user never heard gets the full credit. One A/B test raised recommendation-driven listening by 81% over 60 days. The method needs every eligible item to have a non-zero chance of being shown. [S22]
- Impatient Bandits (2023) uses Thompson sampling and updates its belief from early partial signals. 8 days of activity explain 50% of the variance of a 60-day outcome, and one month explains 95%. [S23]

### 1.6 Diversity and discovery

- Listeners with diverse listening ("generalists") are up to 25 percentage points less likely to leave and up to 35 points more likely to subscribe. Algorithmic listening is less diverse than organic listening, and listeners become more diverse mainly by moving away from algorithmic listening. The study is correlational. [S11]
- Three ways to add diversity to a ranked list: add `alpha * diversity` to the score, interleave a relevance list and a diversity list with probability `alpha`, or optimize a submodular objective. Popularity "is not correlated with relevance", so less popular songs cost little: 8.3% less popularity for 0.21% lower hit rate in the best method. [S24]
- Calibration (Steck 2018): the mix of categories in the list should match the mix in the history. `C_KL = sum_g p(g) * log(p(g) / q(g))`, with `q` smoothed as `0.99 * q + 0.01 * p`. Re-rank greedily on `(1 - lambda) * relevance - lambda * C_KL`. [S25]
- Maximal Marginal Relevance: pick the item with the highest `lambda * relevance - (1 - lambda) * max similarity to the items already picked`. [S26]
- Repeats are normal. Listeners relisten to earlier tracks 66% of the time. [S27] In Deezer sessions, 89.10% of the songs had been heard before. [S28] Recency is the strongest predictor of a repeat. [S29]

### 1.7 Product rules

| Product | Rule | Source |
|---|---|---|
| Discover Weekly | 30 tracks, new every Monday. Since June 2025, up to five genre options | [S30] |
| Release Radar | Every Friday, up to two hours, new releases of followed artists | [S31] |
| Daily Mix | Up to six mixes from clusters of your listening. "Familiar and even favorite music with only a small amount of discovery". Updates daily. A dislike removes the song or artist from all mixes | [S32] |
| On Repeat | Songs from the past 30 days. Updates every five days | [S33] |
| Repeat Rewind | Songs you played more than a month ago. Never shares a track with On Repeat | [S33] |
| daylist | Several updates per day, by time of day and day of week | [S21] |
| Smart Shuffle | In a playlist of more than 15 songs, one suggestion for every three tracks, each one marked | [S34] |
| Fewer Repeats shuffle | Builds several random orders, scores them by recent plays, plays the freshest | [S35] |

### 1.8 Since 2023: generative models

- Reinforcement learning orders the tracks of a playlist with a simulated listener. Random order scored 0.98 and the learned agent 1.94 in simulation. [S36]
- Text2Tracks maps a text prompt straight to track IDs. IDs built from collaborative-filtering vectors reached Hits@10 of 0.270, against 0.182 for IDs built from artist and track names. [S37]
- 2025 and 2026 work uses one user representation for many surfaces (+2.9% discoveries from Home candidate generation) and lets a language model propose whole shelves that then compete in the normal ranking. [S38]

None of this runs without a server and data from many listeners.

## 2. What other apps without a server do

- InnerTune "Quick picks": seeds are the 5 latest plays, the top 5 of the last 7 days, and the top 10 of all time. Candidates are ranked by how many seeds point at them, then 20 are shuffled. "Forgotten favorites": songs where `0.2 * play time 31 to 60 days ago > play time in the last 30 days`. "Similar to": 2 random songs from the most played of the last 14 days, sent to the YouTube Music "related" page. [S39]
- ViMusic: one seed, the song with the highest `sum(play time / (age in days + 1))`. It reads the "You might also like" shelf of the YouTube Music related page. [S40]
- Metrolist: mixes Quick picks with 8 forgotten favorites. It keeps the last 500 radio song IDs and prefers songs that are not in that history. [S41]
- OuterTune computes a local "similar" shelf but ships it switched off. [S42]
- NewPipeExtractor offers two candidate sources: mix playlists (`RD`, `RDMM`, `RDAMVM`, `RDCLAK`) and `YoutubeStreamExtractor.getRelatedItems`. It has no YouTube Music "related" page and no "fans might also like" row. [S43]
- ListenBrainz has free similarity endpoints, but they take MusicBrainz IDs. Muzik would have to send artist names and titles to a third party to get those IDs. [S44]

## 3. Muzik before this change, from the code

Points 1 to 3 describe the code at commit `b74778d`. The change that adds this file fixes them (section 4, changes 1 to 4).

Muzik already matches Spotify in several places: the 30-second line for a skip, one mix per taste seed (Daily Mix), reason chips (BaRT explanations), a cap per artist, and a 1-hour cache. Four things differ from what the research supports.

1. **"Mix in new artists" does nothing on Home.** `recommend` is called with the default `limit = 3` (`MuzikViewModel.kt:607`). The new-artist slot needs `chosen.size % 5 == 4`, which a list of 3 never reaches (`Recommendations.kt:90`). The test uses `limit = 20`, so it passes.
2. **One skip removes a song.** `disliked` is true when `skipCount * 2 >= playCount` (`Recommendations.kt:39`), so one skipped play of a song with no other play hides it from suggestions and mixes until Clear skips. About 35% of all plays end within 30 seconds, and one skip is weak evidence (section 1.1).
3. **Seeds are sticky.** A like adds a fixed `+3` that never decays (`Recommendations.kt:41`), while a play decays to 0.5 in 14 days. Old liked songs therefore keep the top weights, and seeds 2 to 4 stay the same until the listener plays other songs heavily. The ranking is deterministic, so the same seeds give the same 3 picks after each refresh.
4. **No feedback.** The app does not record whether a suggestion was shown, tapped, played, or ignored. No weight in `recommend` can be tested. Spotify's whole stack rests on that record (BaRT reward, long-term credit).

Two more points are smaller:

- The artist bonus is `0.25 * affinity` with affinity from -3 to 3, so up to 0.75. One radio gives a candidate at most 1.0. Known artists can outrank a song that two radios agree on.
- The rank sum `1 - rank / size` treats one top position (1.0) like two middle positions (0.5 + 0.5).

## 4. Recommended changes

Ordered by benefit for the least code. Changes 1 to 7, 9, and 10 are done. Change 8 is built but off, because no hit rate has been measured yet.

| # | Change | Based on | Size |
|---|---|---|---|
| 1 | Done. Make the new-artist slot work with 3 picks: the last pick is a new artist when the others are not. Add a test with the production limit | Daily Mix "small amount of discovery", Smart Shuffle 1 in 3, BaRT 10% exploration | A few lines |
| 2 | Done. Smooth the dislike rule: drop a song when `(skips + 1) / (plays + 3) > 0.5`, which is `skips * 2 > plays + 1`. One skip no longer drops a song; two skips with no full play still do | Skip statistics [S5], skip noise [S6][S7] | One line and a test |
| 3 | Done. Let the like bonus decay: `3 / (1 + age / 90 days)` in place of the fixed `+3`. The 90 days are a judgment, not a number from a source | Short-term and long-term taste, On Repeat window [S33] | SQL change |
| 4 | Done in part: the fourth seed is a rediscover seed, a song with 3 or more unskipped plays and no play for 30 days ("You used to play it"). Change 5 adds the sampled favourite role. Open: an on-repeat role limited to the last 30 days | On Repeat and Repeat Rewind [S33], Daily Mix clusters [S32], InnerTune forgotten favourites [S39] | Medium |
| 5 | Done. The last favourite seed and the last pick are sampled from the top 4 candidates with the weights 1, 1/2, 1/3, 1/4, once per draw. A new draw starts when the 1-hour cache ends or on pull to refresh. Within a draw, a sampled song stays while it is still a candidate. The top favourite is never sampled away | BaRT exploration [S19], InnerTune shuffle [S39] | Small |
| 6 | Done. Each pick that Home shows is saved in the `shows` table, not in a preferences file. A pick ranks lower by `0.2 * shows / (1 + age / 7 days)` for the shows since its last unskipped play, over the last 30 days | Metrolist history of 500 IDs [S41], non-zero show probability [S22] | Small, a preferences file |
| 7 | Done. Each play keeps its source (search, library, collection page, suggestion, mix, radio, queue), and each shown pick keeps its reasons. Settings > Suggestions > Suggestion stats shows, per reason, how many shown picks were then played from Suggested for you without a skip, how many times they were shown, and the plays and skips per source | BaRT reward [S19], organic and programmed plays [S11], Home lessons [S18] | Room version 7, migration, backup version 3 |
| 8 | Built, not the default. `Fusion.RECIPROCAL` uses `sum 1 / (10 + rank)` and scales every bonus and penalty to the score of one first place. The rank sum stays the default until the stats of change 7 show a better hit rate. The listener can switch in Suggestion stats, and each shown pick keeps the fusion that ranked it | RRF [S45] | Small, but a tuning risk |
| 9 | Done. The most played song of the current day block in the last 28 days becomes a seed ("You play it at this time of day") when the block has 12 unskipped plays and the song has 3. Its artist must differ from the latest song's and the top favourite's | CoSeRNN [S9], daylist [S21] | Medium |
| 10 | Done. A session ends at a gap of more than 30 minutes between two play starts. After two skips of an artist in the session, Start radio and the waiting Autoplay songs rank that artist lower at once, and Home picks do so at their next reload | CoSeRNN skip finding [S9] | Small |

Notes on the choices:

- Changes 1 to 3 fix behaviour that the settings and the documentation already promise. They need no new data.
- Changes 5, 6, 9, and 10 use values that no source gives: the pool of 4 and its weights, the shown penalty of 0.2 with a 7-day decay, the block hours (6-11, 12-16, 17-20, 21-0, 1-5) and the limits of 12 and 3 plays, the 30-minute session gap, and the session penalty of 1.0. They are judgments. The stats of change 7 are the way to test them.
- Change 7 counts a hit only when the listener plays a shown pick from Suggested for you and does not skip it. The counts are too high after Clear skip history and while Learn from skips is off, because both leave no skip marks. Home counts a pick as shown when it draws the section, even behind the open player. A pick shown under both fusions and then played counts for both. One listener gives few hits per week, so compare the fusions only after some weeks on each.
- Change 8, RRF: the paper fixed `k = 60` on lists of 1000 documents and found results flat from 10 to 100. With lists of 25 to 50 songs, `k = 60` makes every rank almost equal, so the score becomes "number of radios that contain the song". A smaller `k` (about 10) keeps the rank. No source tells which is better for music radios. That is why it waits for change 7.
- Keep the play decay `1 / (1 + age / 14 days)`. The ACT-R power law (`ln sum age^-0.5`) beat "most recent" by 0.1038 to 0.1017 in R-precision [S27]. That gain is too small for a formula that Android's SQLite cannot compute without `pow`.
- Keep the cap of 2 songs per artist. It does the work of MMR and calibration for a list of 3 picks.
- Product ideas outside Home, not ranked here: one marked suggestion per three songs when a long playlist shuffles [S34], and a shuffle that moves recently played songs later [S35].

## 5. What does not apply

- Collaborative filtering, track vectors, two-tower retrieval, Annoy, and Voyager need the listening of many users.
- Audio models need audio analysis and training on a large catalogue. Spotify's audio features API is deprecated and restricted.
- Bandits with learned reward models, counterfactual training, and A/B tests need many users. One listener produces a few rewards per day. Thompson sampling is sensible only over a handful of arms, such as the four seed roles.
- Sequence models, reinforcement learning for track order, and generative retrieval need a server.
- ListenBrainz and Last.fm similarity would send what the listener plays to a third party. That breaks the rule "Send no personal data".

## 6. Unverified

- "Discover Weekly contains only songs you have not heard", the 30-song length of On Repeat, one track per artist in Release Radar, and a Radio length of about 50 tracks come from third-party pages only.
- Spotify publishes no weights for likes, saves, playlist adds, or repeats.
- The original Steck paper, the Mehrotra 2019 and 2021 papers, and the Discover Weekly slides could not be opened. The calibration formulas come from a 2025 survey [S25].
- Three of my five spot checks were inconclusive: the Deezer repeat share [S28], "a quarter of all streamed songs are skipped within the first five seconds" [S8], and the Smart Shuffle ratio [S34].
- The 2026 Spotify papers ("A Unified Model for Personalization", "From Habits to Discovery", "Textual User Taste") were seen as titles only.

## Sources

- [S1] https://www.spotify.com/us/safetyandprivacy/understanding-recommendations
- [S2] https://support.spotify.com/us/artists/article/how-your-streams-are-counted/
- [S3] Dragone, Mehrotra, Lalmas, WWW 2019: https://mounia-lalmas.blog/wp-content/uploads/2019/03/www2019_rewards.pdf
- [S4] Johnson, 2014: https://stanford.edu/~rezab/nips2014workshop/submits/logmat.pdf
- [S5] Lamere, "The Skip", 2014: https://musicmachinery.com/2014/05/02/the-skip/
- [S6] Meggetto et al., CHIIR 2023: https://arxiv.org/html/2301.03881
- [S7] Meggetto et al., CIKM 2021: https://strathprints.strath.ac.uk/78436/1/Meggetto_etal_CIKM2021_On_skipping_behaviour_types_in_music_streaming_sessions.pdf
- [S8] Montecchio, Roy, Pachet, 2019: https://arxiv.org/html/1903.06008
- [S9] Hansen et al., CoSeRNN, RecSys 2020: https://mounia-lalmas.blog/wp-content/uploads/2020/08/recsys2020.pdf
- [S10] Garcia-Gathright et al., SIGIR 2018: https://841.io/doc/disceval.pdf
- [S11] Anderson et al., WWW 2020: https://www.cs.toronto.edu/~ashton/pubs/alg-effects-spotify-www2020.pdf
- [S12] Hu, Koren, Volinsky, 2008: http://yifanhu.net/PUB/cf.pdf
- [S13] https://arxiv.org/pdf/1708.06520
- [S14] https://arxiv.org/pdf/2401.08818
- [S15] https://github.com/spotify/annoy and https://github.com/spotify/voyager
- [S16] Dieleman, 2014: https://sander.ai/2014/08/05/spotify-cnns.html
- [S17] https://engineering.atspotify.com/2023/04/humans-machines-a-look-behind-spotifys-algotorial-playlists
- [S18] https://engineering.atspotify.com/2021/11/the-rise-and-lessons-learned-of-ml-models-to-personalize-content-on-home-part-i
- [S19] McInerney et al., BaRT, RecSys 2018: https://static1.squarespace.com/static/5ae0d0b48ab7227d232c2bea/t/5ba849e3c83025fa56814f45/1537755637453/BartRecSys.pdf and https://jamesmc.com/blog/2018/10/1/explore-exploit-explain
- [S20] Heggli et al., 2021: https://pmc.ncbi.nlm.nih.gov/articles/PMC8580447/
- [S21] https://newsroom.spotify.com/2023-09-12/ever-changing-playlist-daylist-music-for-all-day/
- [S22] Maystre, Russo, Zhao, 2023: https://arxiv.org/html/2302.03561v3
- [S23] Impatient Bandits: https://arxiv.org/html/2307.09943 and https://arxiv.org/abs/2501.07761
- [S24] Hansen et al., WSDM 2021: https://mounia-lalmas.blog/wp-content/uploads/2021/01/wsdm2021.pdf
- [S25] Calibration survey, 2025: https://arxiv.org/pdf/2507.02643 (Steck 2018: https://dl.acm.org/doi/10.1145/3240323.3240372, not opened)
- [S26] Carbonell, Goldstein, 1998: https://www.cs.cmu.edu/~jgc/publication/The_Use_MMR_Diversity_Based_LTMIR_1998.pdf
- [S27] Reiter-Haas et al., RecSys 2021: https://arxiv.org/html/2108.02138
- [S28] Tran et al., RecSys 2024: https://arxiv.org/html/2408.16578
- [S29] Anderson et al., WWW 2014: https://cs.stanford.edu/people/ashton/pubs/repeat-consumption-www2014.pdf
- [S30] https://newsroom.spotify.com/2025-06-30/discover-weekly-turns-10-celebrating-100-billion-tracks-streamed-and-a-decade-of-personalized-discovery/
- [S31] https://artists.spotify.com/blog/say-hello-to-release-radar
- [S32] https://newsroom.spotify.com/2018-05-18/how-your-daily-mix-just-gets-you/
- [S33] https://newsroom.spotify.com/2019-09-24/introducing-two-new-personalized-playlists-on-repeat-and-repeat-rewind/
- [S34] https://newsroom.spotify.com/2023-03-08/smart-shuffle-new-life-spotify-playlists/
- [S35] https://engineering.atspotify.com/2025/11/shuffle-making-random-feel-more-human
- [S36] Tomasi et al., KDD 2023: https://arxiv.org/html/2310.09123
- [S37] Text2Tracks, 2025: https://arxiv.org/html/2503.24193
- [S38] https://research.atspotify.com/2025/9/generalized-user-representations-for-large-scale-recommendations and https://research.atspotify.com/2026/9/hypothesis-driven-shelf-generation-for-personalised-recommendation
- [S39] InnerTune: https://raw.githubusercontent.com/z-huang/InnerTune/dev/app/src/main/java/com/zionhuang/music/db/DatabaseDao.kt and https://raw.githubusercontent.com/z-huang/InnerTune/dev/app/src/main/java/com/zionhuang/music/viewmodels/HomeViewModel.kt
- [S40] ViMusic: https://raw.githubusercontent.com/vfsfitvnm/ViMusic/master/app/src/main/kotlin/it/vfsfitvnm/vimusic/Database.kt and https://raw.githubusercontent.com/vfsfitvnm/ViMusic/master/app/src/main/kotlin/it/vfsfitvnm/vimusic/ui/screens/home/QuickPicks.kt
- [S41] Metrolist: https://raw.githubusercontent.com/MetrolistGroup/Metrolist/main/shared/src/commonMain/kotlin/com/metrolist/shared/model/RadioRecommendationHistory.kt
- [S42] OuterTune: https://raw.githubusercontent.com/OuterTune/OuterTune/lite/app/src/main/java/com/dd3boh/outertune/viewmodels/HomeViewModel.kt
- [S43] NewPipeExtractor, `dev` branch: `YoutubeStreamExtractor.java`, `YoutubeMixPlaylistExtractor.java`, `YoutubeParsingHelper.java` under https://github.com/TeamNewPipe/NewPipeExtractor/tree/dev/extractor/src/main/java/org/schabi/newpipe/extractor/services/youtube
- [S44] https://labs.api.listenbrainz.org/similar-recordings and https://listenbrainz.readthedocs.io/en/latest/users/api/index.html
- [S45] Cormack, Clarke, Büttcher, SIGIR 2009: https://cormack.uwaterloo.ca/cormacksigir09-rrf.pdf
