
"use client";

import { FormEvent, useState } from "react";

type SearchResult = {
  documentId: number;
  title: string;
  url: string;
  score: number;
  snippet: string;
};

type SearchResponse = {
  query: string;
  currentPage: number;
  pageSize: number;
  totalResults: number;
  totalPages: number;
  hasNextPage: boolean;
  hasPreviousPage: boolean;
  results: SearchResult[];
};

const suggestions = [
  { label: "Mystery books", query: "mystery", icon: "🔎" },
  { label: "Travel books", query: "travel", icon: "🌍" },
  { label: "Romance", query: "romance", icon: "💜" },
  { label: "Classics", query: "classics", icon: "📚" },
  { label: "Philosophy", query: "philosophy", icon: "💭" },
  { label: "Historical fiction", query: "historical", icon: "🏛️" },
];

export default function Home() {
  const [input, setInput] = useState("");
  const [query, setQuery] = useState("");
  const [data, setData] = useState<SearchResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function runSearch(term: string, page = 1) {
    const cleaned = term.trim();
    if (!cleaned) return;

    setInput(cleaned);
    setQuery(cleaned);
    setLoading(true);
    setError("");

    try {
      const params = new URLSearchParams({
        q: cleaned,
        page: String(page),
        size: "10",
      });

      const response = await fetch(`/api/search?${params.toString()}`);

      if (!response.ok) {
        throw new Error("Search request failed. Please try again.");
      }

      const result: SearchResponse = await response.json();
      setData(result);
    } catch (err) {
      setData(null);
      setError(
        err instanceof Error ? err.message : "Something went wrong."
      );
    } finally {
      setLoading(false);
    }
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    runSearch(input, 1);
  }

  return (
    <main className="min-h-screen bg-[#faf8fc] px-5 py-8 text-[#30283a]">
      <div className="mx-auto max-w-4xl">

        {/* Header */}
        <header className="flex items-center justify-between">
          <a href="/" className="text-3xl font-bold tracking-tight text-[#8061a8]">
            seekr<span className="text-[#c49bdd]">.</span>
          </a>
          <span className="rounded-full border border-[#d8c7e8] bg-white px-4 py-2 text-xs font-semibold text-[#8061a8]">
            LIVE DEMO
          </span>
        </header>

        {/* Hero */}
        <section className="pb-10 pt-20 text-center">
          <div className="mb-5 inline-block rounded-full bg-[#eee5f6] px-4 py-2 text-sm text-[#8061a8]">
            Explore the web with Seekr
          </div>

          <h1 className="text-4xl font-bold leading-tight tracking-tight sm:text-6xl">
            Discover something
            <span className="block text-[#9673bb]">new.</span>
          </h1>

          <p className="mx-auto mt-5 max-w-xl text-base leading-7 text-[#82788c]">
            A search engine built from scratch. Search indexed webpages,
            explore relevant results, and see how Seekr ranks information.
          </p>
        </section>

        {/* Search */}
        <form
          onSubmit={handleSubmit}
          className="flex flex-col gap-3 rounded-2xl border border-[#e9dfef] bg-white p-3 shadow-lg shadow-[#8d70a5]/10 sm:flex-row"
        >
          <input
            type="text"
            value={input}
            onChange={(event) => setInput(event.target.value)}
            placeholder="What would you like to discover?"
            className="min-w-0 flex-1 bg-transparent px-4 py-3 text-base outline-none placeholder:text-[#b2a8bb]"
          />

          <button
            type="submit"
            disabled={loading || !input.trim()}
            className="rounded-xl bg-[#8061a8] px-8 py-3 font-semibold text-white transition hover:bg-[#6e508f] disabled:cursor-not-allowed disabled:opacity-50"
          >
            {loading ? "Searching..." : "Search"}
          </button>
        </form>

        {/* Search Suggestions */}
        {!data && !loading && !error && (
          <section className="mt-8">
            <h2 className="mb-4 text-sm font-semibold text-[#655875]">
              Not sure what to search? Try one of these:
            </h2>

            <div className="flex flex-wrap gap-3">
              {suggestions.map((item) => (
                <button
                  key={item.query}
                  onClick={() => runSearch(item.query)}
                  className="rounded-full border border-[#e5d8ef] bg-white px-4 py-3 text-sm text-[#655875] transition hover:-translate-y-0.5 hover:border-[#b99bd5] hover:bg-[#f3edf8] hover:text-[#8061a8]"
                >
                  <span className="mr-2">{item.icon}</span>
                  {item.label}
                </button>
              ))}
            </div>
          </section>
        )}

        {/* Loading */}
        {loading && (
          <div className="py-16 text-center text-[#8061a8]">
            Searching indexed webpages...
          </div>
        )}

        {/* Error */}
        {error && (
          <div className="mt-8 rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700">
            {error}
          </div>
        )}

        {/* Results */}
        {data && !loading && (
          <section className="mt-10">
            <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-xl font-bold">
                  Results for "{query}"
                </h2>
                <p className="mt-1 text-sm text-[#8b8195]">
                  {data.totalResults} indexed pages found
                </p>
              </div>

              <button
                onClick={() => {
                  setData(null);
                  setQuery("");
                  setInput("");
                }}
                className="text-sm font-medium text-[#8061a8] hover:underline"
              >
                Clear search
              </button>
            </div>

            {data.results.length === 0 ? (
              <div className="rounded-2xl border border-[#e9dfef] bg-white p-8 text-center">
                <p className="font-semibold">No matching pages found.</p>
                <p className="mt-2 text-sm text-[#8b8195]">
                  Try another search from the suggestions.
                </p>
              </div>
            ) : (
              <div className="space-y-4">
                {data.results.map((result) => (
                  <article
                    key={result.documentId}
                    className="rounded-2xl border border-[#e9dfef] bg-white p-6 transition hover:-translate-y-0.5 hover:border-[#c7addd] hover:shadow-lg hover:shadow-[#8d70a5]/10"
                  >
                    <a
                      href={result.url}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="text-lg font-semibold text-[#8061a8] hover:underline"
                    >
                      {result.title}
                    </a>

                    <p className="mt-2 break-all text-xs text-[#6b967c]">
                      {result.url}
                    </p>

                    <p className="mt-3 text-sm leading-6 text-[#777080]">
                      {result.snippet}
                    </p>

                    <p className="mt-4 text-xs text-[#a198aa]">
                      Relevance score: {result.score.toFixed(3)}
                    </p>
                  </article>
                ))}
              </div>
            )}

            {/* Pagination */}
            {data.totalPages > 1 && (
              <div className="mt-8 flex items-center justify-center gap-4">
                <button
                  disabled={!data.hasPreviousPage}
                  onClick={() => runSearch(query, data.currentPage - 1)}
                  className="rounded-lg border border-[#e5d8ef] bg-white px-5 py-2 text-sm disabled:opacity-40"
                >
                  Previous
                </button>

                <span className="text-sm text-[#82788c]">
                  Page {data.currentPage} of {data.totalPages}
                </span>

                <button
                  disabled={!data.hasNextPage}
                  onClick={() => runSearch(query, data.currentPage + 1)}
                  className="rounded-lg border border-[#e5d8ef] bg-white px-5 py-2 text-sm disabled:opacity-40"
                >
                  Next
                </button>
              </div>
            )}
          </section>
        )}

        {/* About the demo */}
        <section className="mt-20 rounded-3xl border border-[#e7d9f0] bg-[#f1eaf7] p-7 sm:p-9">
          <p className="text-xs font-bold uppercase tracking-widest text-[#9673bb]">
            About this demo
          </p>

          <h2 className="mt-3 text-2xl font-bold">
            More than just a search box.
          </h2>

          <p className="mt-4 max-w-2xl text-sm leading-7 text-[#71657e]">
            Seekr is a custom-built Java search engine. Its crawler discovers
            webpages, extracts their content, stores documents in PostgreSQL,
            and uses a custom inverted index with TF-IDF and BM25 ranking to
            retrieve relevant results.
          </p>

          <p className="mt-4 text-sm leading-7 text-[#71657e]">
            This live demo currently searches a small collection of real
            webpages from Books to Scrape, a practice website for web scraping.
          </p>
        </section>

        {/* Technologies */}
        <section className="py-14">
          <h2 className="text-center text-xl font-bold">
            Built with
          </h2>

          <div className="mt-6 flex flex-wrap justify-center gap-3">
            {[
              "Java",
              "Spring Boot",
              "PostgreSQL",
              "Next.js",
              "TypeScript",
              "BM25",
              "TF-IDF",
            ].map((technology) => (
              <span
                key={technology}
                className="rounded-xl border border-[#e9dfef] bg-white px-5 py-3 text-sm font-medium text-[#71657e]"
              >
                {technology}
              </span>
            ))}
          </div>
        </section>

        {/* Footer */}
        <footer className="border-t border-[#e9dfef] py-7 text-center text-xs text-[#a198aa]">
          Seekr — A search engine built from scratch.
        </footer>

      </div>
    </main>
  );
}
