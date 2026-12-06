
import { NextResponse } from "next/server";

export async function GET(request: Request) {
  const { searchParams } = new URL(request.url);

  const query = searchParams.get("q")?.trim() ?? "";
  const page = searchParams.get("page") ?? "1";
  const size = searchParams.get("size") ?? "10";

  if (!query) {
    return NextResponse.json(
      { message: "Please enter a search query." },
      { status: 400 }
    );
  }

  const pageNumber = Number(page);
  const pageSize = Number(size);

  if (!Number.isInteger(pageNumber) || pageNumber < 1) {
    return NextResponse.json(
      { message: "Page number must be at least 1." },
      { status: 400 }
    );
  }

  if (!Number.isInteger(pageSize) || pageSize < 1 || pageSize > 50) {
    return NextResponse.json(
      { message: "Page size must be between 1 and 50." },
      { status: 400 }
    );
  }

  const apiBase = (
    process.env.SEEKR_API_URL ?? "http://localhost:8080"
  ).replace(/\/+$/, "");

  const params = new URLSearchParams({
    q: query,
    page: String(pageNumber),
    size: String(pageSize),
  });

  try {
    const response = await fetch(
      `${apiBase}/api/search?${params.toString()}`,
      {
        method: "GET",
        headers: {
          Accept: "application/json",
        },
        cache: "no-store",
      }
    );

    const body = await response.text();

    let result: unknown;

    try {
      result = body ? JSON.parse(body) : {};
    } catch {
      result = {
        message: "The search service returned an invalid response.",
      };
    }

    if (!response.ok) {
      return NextResponse.json(result, {
        status: response.status,
      });
    }

    return NextResponse.json(result);
  } catch {
    return NextResponse.json(
      {
        message:
          "Cannot connect to the Seekr search engine. Make sure the Java backend is running.",
      },
      { status: 503 }
    );
  }
}
