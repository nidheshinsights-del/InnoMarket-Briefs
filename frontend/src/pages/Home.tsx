import {
  useEffect,
  useMemo,
  useState,
} from 'react';

import type {
  TouchEvent,
} from 'react';

import {
  Calendar,
  UserCog,
  FileText,
} from 'lucide-react';

import {
  getContentRange,
} from '../api/content';

import {
  getMembership,
} from '../api/membership';

import {
  isMembershipActive,
} from '../membership/membershipAccess';

import {
  logError,
} from '../utils/logger';

import {
  ApiError,
} from '../api/client';

import type {
  Category,
  ContentItem,
} from '../types/content';

interface HomeProps {
  onProfile: () => void;
  paymentNotice?: string;
}

const categories: {
  key: 'ALL' | Category;
  label: string;
}[] = [
  {
    key: 'ALL',
    label: 'All',
  },
  {
    key: 'NIFTY50',
    label: 'NIFTY-50',
  },
  {
    key: 'NASDAQ100',
    label: 'NASDAQ-100',
  },
];

function categoryLabel(
  category: Category,
) {
  return category === 'NIFTY50'
    ? 'NIFTY-50'
    : 'NASDAQ-100';
}

const MAX_DATE_RANGE_DAYS =
  31;

function formatLocalDate(
  date: Date,
) {
  const year =
    date.getFullYear();
  const month = String(
    date.getMonth() + 1,
  ).padStart(2, '0');
  const day = String(
    date.getDate(),
  ).padStart(2, '0');

  return `${year}-${month}-${day}`;
}

function enumerateDates(
  from: string,
  to: string,
) {
  const start = new Date(
    `${from}T00:00:00`,
  );
  const end = new Date(
    `${to}T00:00:00`,
  );

  if (
    Number.isNaN(
      start.getTime(),
    ) ||
    Number.isNaN(
      end.getTime(),
    ) ||
    end < start
  ) {
    return [];
  }

  const dates: string[] =
    [];
  const current = new Date(
    start,
  );

  while (current <= end) {
    dates.push(
      formatLocalDate(
        current,
      ),
    );
    current.setDate(
      current.getDate() + 1,
    );
  }

  return dates;
}

function todayDate() {
  return formatLocalDate(
    new Date(),
  );
}

function defaultFromDate() {
  return formatLocalDate(
    new Date(Date.now() - 7 * 86400000),
  );
}

function PostCard({
  content,
}: {
  content: ContentItem;
}) {
  const [
    currentIndex,
    setCurrentIndex,
  ] = useState(0);

  const [
    touchStartX,
    setTouchStartX,
  ] = useState<number | null>(null);

  const images = [
    ...content.images,
  ].sort(
    (a, b) =>
      a.order - b.order,
  );

  const imageCount =
    images.length;

  const hasMultiple =
    imageCount > 1;

  /*
   * The image list can shrink when content changes, so clamp the
   * active index for rendering instead of writing state from an effect.
   */
  const safeIndex =
    imageCount > 0
      ? Math.min(
          currentIndex,
          imageCount - 1,
        )
      : 0;

  function previousImage() {
    setCurrentIndex(
      (value) =>
        Math.max(
          0,
          value - 1,
        ),
    );
  }

  function nextImage() {
    setCurrentIndex(
      (value) =>
        Math.min(
          imageCount - 1,
          value + 1,
        ),
    );
  }

  function handleTouchStart(
    event: TouchEvent<HTMLDivElement>,
  ) {
    if (!hasMultiple) {
      return;
    }

    setTouchStartX(
      event.touches[0].clientX,
    );
  }

  function handleTouchEnd(
    event: TouchEvent<HTMLDivElement>,
  ) {
    if (
      !hasMultiple ||
      touchStartX === null
    ) {
      setTouchStartX(null);
      return;
    }

    const touchEndX =
      event.changedTouches[0]
        .clientX;

    const distance =
      touchStartX -
      touchEndX;

    const swipeThreshold =
      50;

    if (
      Math.abs(distance) >=
      swipeThreshold
    ) {
      if (distance > 0) {
        nextImage();
      } else {
        previousImage();
      }
    }

    setTouchStartX(null);
  }

  function handleTouchCancel() {
    setTouchStartX(null);
  }

  const currentImage =
    images[safeIndex];

  return (
    <article
      className="
        mb-8
        overflow-hidden
        rounded-2xl
        border
        border-gray-800
        bg-[#111827]
        shadow-[0_12px_40px_rgba(0,0,0,0.25)]
      "
    >
      {/* Image Carousel */}
      <div
        className="
          relative
          aspect-[4/3]
          w-full
          overflow-hidden
          bg-[#030712]
          touch-pan-y
          select-none
        "
        onTouchStart={
          handleTouchStart
        }
        onTouchEnd={
          handleTouchEnd
        }
        onTouchCancel={
          handleTouchCancel
        }
      >

        {/* Category badge */}
        <div
          className={`
            absolute
            left-4
            top-4
            z-30
            rounded-full
            px-3
            py-1
            text-xs
            font-bold
            shadow-md
            ${
              content.category ===
              'NIFTY50'
                ? 'bg-blue-600 text-white'
                : 'bg-purple-600 text-white'
            }
          `}
        >
          {categoryLabel(
            content.category,
          )}
        </div>

        {/* Image counter */}
        {hasMultiple && (
          <div
            className="
              absolute
              right-4
              top-4
              z-30
              rounded-full
              bg-black/70
              px-3
              py-1
              text-xs
              font-semibold
              text-white
              backdrop-blur-sm
            "
          >
            {safeIndex + 1} /{' '}
            {imageCount}
          </div>
        )}

        {/* Current image */}
        {currentImage ? (
          <div
            className="
              absolute
              inset-0
              flex
              items-center
              justify-center
              bg-[#030712]
            "
          >
            <img
              key={
                currentImage.r2Key
              }
              src={
                currentImage.url
              }
              alt=""
              draggable={false}
              className="
                block
                h-full
                w-full
                object-contain
              "
            />
          </div>
        ) : (
          <div
            className="
              absolute
              inset-0
              flex
              items-center
              justify-center
              text-sm
              text-gray-500
            "
          >
            No images available
          </div>
        )}

        {/* Previous image */}
        {hasMultiple && (
          <button
            type="button"
            aria-label="Previous image"
            onClick={previousImage}
            disabled={safeIndex === 0}
            className="
              absolute
              left-3
              top-1/2
              z-30
              flex
              h-10
              w-10
              -translate-y-1/2
              items-center
              justify-center
              rounded-full
              border
              border-white/10
              bg-black/60
              text-white
              backdrop-blur-sm
              transition
              hover:bg-black/80
              disabled:cursor-not-allowed
              disabled:opacity-30
            "
          >
            <svg
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth={2}
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
              className="h-5 w-5"
            >
              <path d="M15 18l-6-6 6-6" />
            </svg>
          </button>
        )}

        {/* Next image */}
        {hasMultiple && (
          <button
            type="button"
            aria-label="Next image"
            onClick={nextImage}
            disabled={
              safeIndex ===
              imageCount - 1
            }
            className="
              absolute
              right-3
              top-1/2
              z-30
              flex
              h-10
              w-10
              -translate-y-1/2
              items-center
              justify-center
              rounded-full
              border
              border-white/10
              bg-black/60
              text-white
              backdrop-blur-sm
              transition
              hover:bg-black/80
              disabled:cursor-not-allowed
              disabled:opacity-30
            "
          >
            <svg
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth={2}
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
              className="h-5 w-5"
            >
              <path d="M9 18l6-6-6-6" />
            </svg>
          </button>
        )}

        {/* Pagination dots */}
        {hasMultiple && (
          <div
            className="
              absolute
              bottom-3
              left-0
              right-0
              z-30
              flex
              justify-center
              gap-1.5
            "
          >
            {images.map(
              (_, index) => (
                <button
                  key={index}
                  type="button"
                  aria-label={`Go to image ${
                    index + 1
                  }`}
                  onClick={() =>
                    setCurrentIndex(
                      index,
                    )
                  }
                  className={`
                    h-1.5
                    rounded-full
                    transition-all
                    ${
                      index ===
                      safeIndex
                        ? 'w-5 bg-white'
                        : 'w-1.5 bg-white/50'
                    }
                  `}
                />
              ),
            )}
          </div>
        )}

      </div>

      {/* Briefing information */}
      <div
        className="
          flex
          items-center
          justify-between
          bg-[#111827]
          px-4
          py-4
        "
      >
        <div>
          <p
            className="
              text-xs
              font-medium
              text-gray-500
            "
          >
            Daily briefing
          </p>

          <p
            className="
              mt-1
              text-sm
              font-semibold
              text-white
            "
          >
            {content.date}
          </p>
        </div>

        {content.research?.url && (
          <a
            href={
              content.research.url
            }
            target="_blank"
            rel="noopener noreferrer"
            className="
              flex
              items-center
              gap-2
              rounded-xl
              bg-[#1f2937]
              px-3
              py-2
              text-xs
              font-semibold
              text-gray-200
              transition
              hover:bg-[#273449]
            "
          >
            <FileText
              size={15}
            />

            Download Report
          </a>
        )}
      </div>
    </article>
  );
}

export default function Home({
  onProfile,
  paymentNotice,
}: HomeProps) {
  const [
    activeTab,
    setActiveTab,
  ] = useState<
    'ALL' | Category
  >('ALL');

  const [
    fromDate,
    setFromDate,
  ] = useState(
    defaultFromDate,
  );

  const [
    toDate,
    setToDate,
  ] = useState(
    todayDate,
  );

  const [
    draftFromDate,
    setDraftFromDate,
  ] = useState(
    defaultFromDate,
  );

  const [
    draftToDate,
    setDraftToDate,
  ] = useState(
    todayDate,
  );

  const [
    datePickerOpen,
    setDatePickerOpen,
  ] = useState(false);

  const [
    dateFilterError,
    setDateFilterError,
  ] = useState('');

  const [
    activeCategories,
    setActiveCategories,
  ] = useState<
    Category[]
  >([]);

  const [
    contents,
    setContents,
  ] = useState<
    ContentItem[]
  >([]);

  const [
    loading,
    setLoading,
  ] = useState(true);

  const [
    error,
    setError,
  ] = useState('');

  const [
    membershipReady,
    setMembershipReady,
  ] = useState(false);

  useEffect(() => {
    let cancelled = false;

    async function loadMemberships() {
      setLoading(true);
      setError('');
      setMembershipReady(false);

      const membershipCategories = [
        'NIFTY50',
        'NASDAQ100',
      ] as Category[];

      const nextActive:
        Category[] = [];
      let membershipFailures = 0;

      for (const category of membershipCategories) {
        try {
          const membership =
            await getMembership(
              category,
            );

          if (
            isMembershipActive(
              membership,
            )
          ) {
            nextActive.push(
              category,
            );
          }
        } catch (membershipError) {
          membershipFailures += 1;

          logError(
            `Unable to load ${category} membership`,
            membershipError,
          );
        }
      }

      if (cancelled) {
        return;
      }

      if (
        membershipFailures ===
        membershipCategories.length
      ) {
        setActiveCategories([]);
        setError(
          'Unable to check your memberships. Please try again.',
        );
        setLoading(false);
        return;
      }

      if (nextActive.length === 0) {
        setActiveCategories([]);
        setContents([]);
        setError(
          'You do not have an active membership.',
        );
        setLoading(false);
        return;
      }

      setActiveCategories(
        nextActive,
      );
      setMembershipReady(true);
    }

    loadMemberships();

    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    if (
      !membershipReady ||
      activeCategories.length === 0
    ) {
      return;
    }

    let cancelled = false;

    async function loadContent() {
      setLoading(true);
      setError('');

      const dates = enumerateDates(
        fromDate,
        toDate,
      );

      if (dates.length === 0) {
        setContents([]);
        setError(
          'Choose a valid from and to date.',
        );
        setLoading(false);
        return;
      }

      const requests =
        activeCategories.map(
          async (category) => {
            try {
              return await getContentRange(
                category,
                fromDate,
                toDate,
              );
            } catch (loadError) {
              if (
                loadError instanceof
                  ApiError &&
                (
                  loadError.status ===
                    403 ||
                  loadError.status ===
                    404
                )
              ) {
                return [];
              }

              logError(
                `Unable to load ${category} content range`,
                loadError,
              );
              return [];
            }
          },
        );

      const ranges = await Promise.all(
        requests,
      );

      const result = ranges
        .flat()
        .filter(
          (
            content,
          ): content is ContentItem =>
            content !== null,
        )
        .sort((a, b) =>
          b.date.localeCompare(
            a.date,
          ),
        );

      if (cancelled) {
        return;
      }

      setContents(result);

      if (result.length === 0) {
        setError(
          // 'No briefings are available for the selected dates.',
          'Please select dates between October 1 and 31 as only these dates have market research data available.',
        );
      }

      setLoading(false);
    }

    loadContent();

    return () => {
      cancelled = true;
    };
  }, [
    activeCategories,
    fromDate,
    toDate,
    membershipReady,
  ]);

  const filtered =
    useMemo(
      () =>
        contents.filter(
          (content) =>
            activeTab ===
              'ALL' ||
            content.category ===
              activeTab,
        ),
      [
        contents,
        activeTab,
      ],
    );

  function applyDateFilter() {
    const dates = enumerateDates(
      draftFromDate,
      draftToDate,
    );

    if (dates.length === 0) {
      setDateFilterError(
        'To date must be on or after from date.',
      );
      return;
    }

    if (
      dates.length >
      MAX_DATE_RANGE_DAYS
    ) {
      setDateFilterError(
        `Choose a range of ${MAX_DATE_RANGE_DAYS} days or fewer.`,
      );
      return;
    }

    setDateFilterError('');
    setFromDate(draftFromDate);
    setToDate(draftToDate);
    setDatePickerOpen(false);
  }

  return (
    <div
      className="
        min-h-[100dvh]
        bg-[#030712]
        pb-[env(safe-area-inset-bottom)]
        text-white
      "
    >

      {/* =====================================================
          HOME HEADER
          ===================================================== */}

      <header
        className="
          sticky
          top-0
          z-40
          flex
          items-center
          justify-between
          border-b
          border-gray-800
          bg-[#111827]
          px-4
          pb-3
          pt-[calc(env(safe-area-inset-top)+0.75rem)]
        "
      >

        {/* Page title */}
        <h1
          className="
            text-xl
            font-extrabold
            leading-tight
            tracking-tight
            text-white
          "
        >
          Home
        </h1>

        {/* Profile */}
        <button
          type="button"
          onClick={onProfile}
          aria-label="Open profile"
          className="
            flex
            h-10
            w-10
            items-center
            justify-center
            rounded-full
            bg-[#1f2937]
            text-gray-300
            transition
            hover:bg-[#273449]
            active:scale-95
          "
        >
          <UserCog
            className="h-5 w-5"
            strokeWidth={1.8}
          />
        </button>

      </header>

      {paymentNotice && (
        <p
          className="
            mx-4
            mt-4
            rounded-2xl
            border
            border-white/10
            bg-white/5
            px-4
            py-3
            text-sm
            text-white/80
          "
        >
          {paymentNotice}
        </p>
      )}

      <main className="p-4">

        {/* Category tabs + date filter */}
        <div className="relative mb-6">
          <div
            className="
              flex
              items-center
              gap-2
            "
          >
            <div
              className="
                flex
                min-w-0
                flex-1
                gap-2
                overflow-x-auto
                pb-1
                scrollbar-hide
              "
            >
              {categories.map(
                (category) => (
                  <button
                    key={
                      category.key
                    }
                    type="button"
                    onClick={() =>
                      setActiveTab(
                        category.key,
                      )
                    }
                    className={`
                      inline-flex
                      h-11
                      shrink-0
                      items-center
                      justify-center
                      rounded-full
                      border
                      px-5
                      text-[15px]
                      font-medium
                      leading-none
                      whitespace-nowrap
                      transition-colors
                      ${
                        activeTab ===
                        category.key
                          ? 'border-[#f9fafb] bg-[#f9fafb] text-[#111827]'
                          : 'border-[#334155] bg-[#1f2937] text-[#E5E7EB] hover:border-[#64748b] hover:text-white'
                      }
                    `}
                  >
                    {category.label}
                  </button>
                ),
              )}
            </div>

            <button
              type="button"
              onClick={() => {
                setDraftFromDate(
                  fromDate,
                );
                setDraftToDate(
                  toDate,
                );
                setDateFilterError(
                  '',
                );
                setDatePickerOpen(
                  (open) =>
                    !open,
                );
              }}
              aria-label="Filter by date"
              aria-expanded={
                datePickerOpen
              }
              className={`
                inline-flex
                h-11
                w-11
                shrink-0
                items-center
                justify-center
                rounded-full
                border
                transition-colors
                ${
                  datePickerOpen
                    ? 'border-[#f9fafb] bg-[#f9fafb] text-[#111827]'
                    : 'border-[#334155] bg-[#1f2937] text-[#E5E7EB] hover:border-[#64748b] hover:text-white'
                }
              `}
            >
              <Calendar
                size={18}
                strokeWidth={1.8}
              />
            </button>
          </div>

          {datePickerOpen && (
            <div
              className="
                mt-3
                space-y-3
                rounded-2xl
                border
                border-[#334155]
                bg-[#111827]
                p-4
              "
            >
              <label
                className="
                  block
                  text-xs
                  font-semibold
                  uppercase
                  tracking-wide
                  text-white/40
                "
              >
                From
                <input
                  type="date"
                  value={
                    draftFromDate
                  }
                  onChange={(
                    event,
                  ) =>
                    setDraftFromDate(
                      event
                        .target
                        .value,
                    )
                  }
                  className="
                    date-filter-input
                    block
                    mt-1.5
                    h-11
                    min-w-0
                    w-full
                    max-w-full
                    rounded-xl
                    border
                    border-[#334155]
                    bg-[#1f2937]
                    px-3
                    text-sm
                    text-white
                    outline-none
                    [color-scheme:dark]
                    focus:border-[#64748b]
                  "
                />
              </label>

              <label
                className="
                  block
                  text-xs
                  font-semibold
                  uppercase
                  tracking-wide
                  text-white/40
                "
              >
                To
                <input
                  type="date"
                  value={
                    draftToDate
                  }
                  onChange={(
                    event,
                  ) =>
                    setDraftToDate(
                      event
                        .target
                        .value,
                    )
                  }
                  className="
                    date-filter-input
                    block
                    mt-1.5
                    h-11
                    min-w-0
                    w-full
                    max-w-full
                    rounded-xl
                    border
                    border-[#334155]
                    bg-[#1f2937]
                    px-3
                    text-sm
                    text-white
                    outline-none
                    [color-scheme:dark]
                    focus:border-[#64748b]
                  "
                />
              </label>

              {dateFilterError && (
                <p
                  className="
                    text-xs
                    text-red-400
                  "
                >
                  {dateFilterError}
                </p>
              )}

              <button
                type="button"
                onClick={
                  applyDateFilter
                }
                className="
                  h-11
                  w-full
                  rounded-xl
                  bg-[#f9fafb]
                  text-sm
                  font-bold
                  text-[#111827]
                  hover:bg-[#e5e7eb]
                "
              >
                Apply
              </button>
            </div>
          )}
        </div>

        {/* Loading */}
        {loading && (
          <div
            className="
              flex
              justify-center
              py-20
            "
          >
            <div
              className="
                h-10
                w-10
                animate-spin
                rounded-full
                border-4
                border-blue-500/20
                border-t-blue-500
              "
            />
          </div>
        )}

        {/* Error */}
        {!loading &&
          error && (
            <div
              className="
                rounded-2xl
                border
                border-gray-700
                bg-[#111827]
                p-6
                text-center
              "
            >
              <p
                className="
                  text-sm
                  font-semibold
                  text-gray-200
                "
              >
                {error}
              </p>

              <p
                className="
                  mt-2
                  text-xs
                  leading-5
                  text-gray-500
                "
              >
                Check your active
                memberships in
                your profile.
              </p>

              <div className="mt-5 flex items-center justify-center gap-3">
                <button
                  type="button"
                  onClick={() => {
                    setDraftFromDate(fromDate);
                    setDraftToDate(toDate);
                    setDatePickerOpen(true);
                  }}
                  className="
                    rounded-xl
                    border
                    border-gray-700
                    bg-[#1f2937]
                    px-4
                    py-2.5
                    text-sm
                    font-semibold
                    text-white
                    transition
                    hover:bg-[#374151]
                  "
                >
                  Change Dates
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setError('');
                    setLoading(true);
                    setFromDate(defaultFromDate());
                    setToDate(todayDate());
                  }}
                  className="
                    rounded-xl
                    bg-white
                    px-4
                    py-2.5
                    text-sm
                    font-semibold
                    text-gray-900
                    transition
                    hover:bg-gray-200
                  "
                >
                  Retry
                </button>
              </div>
            </div>
          )}

        {/* Empty state */}
        {!loading &&
          !error &&
          filtered.length ===
            0 && (
            <div
              className="
                py-12
                text-center
                text-sm
                text-gray-500
              "
            >
              No briefings found.
            </div>
          )}

        {/* Briefings */}
        {!loading &&
          filtered.map(
            (content) => (
              <PostCard
                key={`${content.category}-${content.date}`}
                content={content}
              />
            ),
          )}

      </main>
    </div>
  );
}
